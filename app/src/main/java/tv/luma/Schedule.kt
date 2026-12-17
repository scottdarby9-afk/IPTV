package tv.luma

import android.util.Base64
import android.util.Xml
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.URL
import java.net.URLEncoder
import java.util.zip.GZIPInputStream
import java.text.SimpleDateFormat
import java.util.Locale

const val HALF=1800000L
fun shiftGuide(from:Long,base:Long,limit:Long,right:Boolean)=
    (from+if(right)HALF else -HALF).coerceIn(base,limit)

data class Show(val start:Long,val end:Long,val title:String,val description:String)
fun List<Show>.onAir(at:Long)=firstOrNull { at>=it.start && at<it.end }
private val xmlClock=object:ThreadLocal<SimpleDateFormat>(){
    override fun initialValue()=SimpleDateFormat("yyyyMMddHHmmss Z",Locale.US).apply { isLenient=false }
}
fun stamp(value:String):Long? {
    val text=value.trim()
    val digits=text.takeWhile { it.isDigit() }
    if(digits.length !in listOf(12,14))return null
    val zone=text.drop(digits.length).trim().replace(":","").let { if(it.isEmpty() || it=="Z") "+0000" else it }
    return runCatching {
        xmlClock.get()!!.parse(digits.padEnd(14,'0')+" "+zone)?.time
    }.getOrNull()
}
fun window(shows:List<Show>,from:Long,to:Long):List<Show>{
    val result=mutableListOf<Show>()
    var cursor=from
    for(show in shows.sortedBy { it.start }){
        if(show.end<=cursor || show.start>=to || show.end<=show.start)continue
        if(show.start>cursor)result+=Show(cursor,show.start,"","")
        result+=show.copy(start=maxOf(cursor,show.start),end=minOf(show.end,to))
        cursor=minOf(show.end,to)
    }
    if(cursor<to)result+=Show(cursor,to,"","")
    return result
}

class Schedule(config:JSONObject,channels:List<Stream>,private val db:Listings,val days:Int){
    private val server=config.getString("server")
    private val feed=config.optString("xml").ifBlank { config.optString("autoXml") }
    private fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
    private val login=if(config.optString("user").isBlank())runCatching { playlistLogin(server) }.getOrDefault(emptyMap()) else emptyMap()
    private val api=if(login.isNotEmpty())
        server.substringBefore("?").removeSuffix("get.php")+"player_api.php?username="+enc(login.getValue("username"))+
            "&password="+enc(login.getValue("password"))+"&action=get_short_epg&limit=500&stream_id="
        else if(config.optString("user").isEmpty()) "" else
        server.trimEnd('/')+"/player_api.php?username="+enc(config.getString("user"))+
            "&password="+enc(config.getString("pass"))+"&action=get_short_epg&limit=500&stream_id="
    private val feeds=listOf(feed,config.optString("autoXml"),config.optString("secondary")).filter { it.isNotBlank() }.distinct()
    private val ids=channels.mapTo(hashSetOf()){ it.epg.ifBlank { it.name } }
    private val permits=Semaphore(2)
    val available=feeds.isNotEmpty() || api.isNotBlank()
    val m3u=config.optString("user").isEmpty()
    val attached=config.optString("secondary").isNotBlank()
    val revision=kotlinx.coroutines.flow.MutableStateFlow(0)
    val status=kotlinx.coroutines.flow.MutableStateFlow("")
    private val refreshed=java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private fun digest(key:String)=Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(key.toByteArray()),Base64.NO_WRAP)
    private val sources=feeds.map { digest(server+it) }
    private val apiKey=digest(api)
    suspend fun refresh()=withContext(Dispatchers.IO){
        refreshed.clear()
        db.prune(System.currentTimeMillis(),days)
        var failures=0
        for((i,url) in feeds.withIndex()){
            status.value="Updating listings…"
            try { readXml(url,sources[i]) }
            catch(e:CancellationException){throw e}
            catch(_:Exception){ failures++ }
            revision.value++
        }
        status.value=when {
            failures>0 -> "Guide update incomplete • using saved listings"
            !available -> "Add XMLTV in Settings"
            else -> "Updated "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(java.util.Date())
        }
        revision.value++
    }
    private fun key(ch:Stream)=ch.epg.ifBlank { ch.name }
    suspend fun saved(ch:Stream)=withContext(Dispatchers.IO){
        val until=horizon(System.currentTimeMillis(),days)
        val result=mutableListOf<Show>()
        for(source in sources+apiKey){
            val incoming=db.read(source,key(ch),until)
            if(result.isEmpty())result.addAll(incoming)
            else result.addAll(incoming.filter { b->result.none { a->a.start<b.end && b.start<a.end } })
        }
        result.sortedBy { it.start }
    }
    suspend fun programmes(channel:Stream):List<Show> = withContext(Dispatchers.IO){
        val cached=saved(channel)
        if(api.isBlank() || (feed.isNotBlank() && cached.isNotEmpty()))return@withContext cached
        val id=channel.url.substringBefore('?').substringAfterLast('/').substringBefore('.').toLongOrNull() ?: return@withContext cached
        permits.withPermit {
            ensureActive()
            if(id.toString() in refreshed)return@withPermit cached
            val list=JSONObject(fetch(api+id).use { it.readText() }).optJSONArray("epg_listings")
            fun decode(text:String)=runCatching { String(Base64.decode(text,Base64.DEFAULT),Charsets.UTF_8) }.getOrDefault(text)
            val shows=buildList {
                repeat(list?.length() ?: 0){ i->
                    val row=list!!.getJSONObject(i)
                    val start=row.optLong("start_timestamp")*1000
                    val end=row.optLong("stop_timestamp")*1000
                    if(start>0 && end>start)add(Show(start,end,decode(row.optString("title")),decode(row.optString("description"))))
                }
            }
            val until=horizon(System.currentTimeMillis(),days)
            db.save(apiKey,shows.filter { it.start<until && it.end>System.currentTimeMillis()-HALF }.map {key(channel) to it})
            refreshed.add(id.toString())
            saved(channel)
        }
    }
    private suspend fun readXml(feed:String,source:String){
        val now=System.currentTimeMillis()
        val until=horizon(now,days)
        val batch=mutableListOf<Pair<String,Show>>()
        var count=0
        val url=URL(URL(server),feed)
        require(url.protocol in listOf("https","http"))
        url.openConnection().apply { connectTimeout=12000; readTimeout=30000 }.getInputStream().buffered().use { raw->
            raw.mark(2)
            val gzip=raw.read()==31 && raw.read()==139
            raw.reset()
            val parser=Xml.newPullParser()
            parser.setInput(if(gzip) GZIPInputStream(raw) else raw,null)
            while(parser.next()!=XmlPullParser.END_DOCUMENT){
                if(parser.eventType!=XmlPullParser.START_TAG || parser.name!="programme")continue
                currentCoroutineContext().ensureActive()
                val id=parser.getAttributeValue(null,"channel") ?: continue
                if(id !in ids)continue
                val start=stamp(parser.getAttributeValue(null,"start").orEmpty()) ?: continue
                if(start>=until)continue
                val end=stamp(parser.getAttributeValue(null,"stop").orEmpty()) ?: continue
                if(end<=now-HALF || end<=start)continue
                var title=""
                var desc=""
                val depth=parser.depth
                while(parser.next()!=XmlPullParser.END_DOCUMENT){
                    if(parser.eventType==XmlPullParser.END_TAG && parser.depth==depth)break
                    if(parser.eventType==XmlPullParser.START_TAG)when(parser.name){
                        "title"->title=parser.nextText()
                        "desc"->desc=parser.nextText().take(600)
                    }
                }
                batch.add(id to Show(start,end,title,desc))
                count++
                if(batch.size>=500){
                    db.save(source,batch)
                    batch.clear()
                    if(count==500)revision.value++
                }
            }
        }
        db.save(source,batch)
        require(count>0)
    }
}
