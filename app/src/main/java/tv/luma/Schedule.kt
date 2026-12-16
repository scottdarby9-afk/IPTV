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
data class Show(val start:Long,val end:Long,val title:String,val description:String)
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

class Schedule(config:JSONObject,channels:List<Stream>){
    private val server=config.getString("server")
    private val feed=config.optString("xml").ifBlank { config.optString("autoXml") }
    private fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
    private val login=if(server!="demo" && config.optString("user").isBlank())runCatching { playlistLogin(server) }.getOrDefault(emptyMap()) else emptyMap()
    private val api=if(login.isNotEmpty())
        server.substringBefore("?").removeSuffix("get.php")+"player_api.php?username="+enc(login.getValue("username"))+
            "&password="+enc(login.getValue("password"))+"&action=get_short_epg&limit=10&stream_id="
        else if(config.optString("user").isEmpty()) "" else
        server.trimEnd('/')+"/player_api.php?username="+enc(config.getString("user"))+
            "&password="+enc(config.getString("pass"))+"&action=get_short_epg&limit=10&stream_id="
    private val ids=if(feed.isBlank()) emptySet() else channels.mapTo(hashSetOf()){ it.epg.ifBlank { it.name } }
    private val permits=Semaphore(2)
    private val cache=android.util.LruCache<String,Pair<Long,List<Show>>>(300)
    private var xml:Map<String,List<Show>>?=null
    private var xmlTime=0L
    private val lock=kotlinx.coroutines.sync.Mutex()
    val demo=server=="demo"
    val available=demo || feed.isNotBlank() || api.isNotBlank()
    suspend fun programmes(channel:Stream):List<Show> = withContext(Dispatchers.IO){
        val now=System.currentTimeMillis()
        if(demo){
            val base=now-now%HALF
            return@withContext List(6){ Show(base+it*HALF,base+(it+1)*HALF,channel.name,"Demo schedule  •  Blender Foundation short film") }
        }
        if(feed.isNotBlank()){
            lock.lock()
            try {
                val index=xml?.takeIf { now-xmlTime<3*HALF } ?: readXml().also { xml=it; xmlTime=now }
                return@withContext index[channel.epg.ifBlank { channel.name }].orEmpty()
            } finally { lock.unlock() }
        }
        if(api.isBlank())return@withContext emptyList()
        val id=channel.url.substringBefore('?').substringAfterLast('/').substringBefore('.').toLong()
        permits.withPermit {
            ensureActive()
            cache.get(id.toString())?.let { if(now-it.first<15*60000L)return@withPermit it.second }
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
            cache.put(id.toString(),now to shows)
            shows
        }
    }
    private suspend fun readXml():Map<String,List<Show>>{
        val now=System.currentTimeMillis()
        val result=hashMapOf<String,MutableList<Show>>()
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
                if(start>now+8*HALF)continue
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
                result.getOrPut(id){mutableListOf()}.add(Show(start,end,title,desc))
            }
        }
        return result
    }
}
