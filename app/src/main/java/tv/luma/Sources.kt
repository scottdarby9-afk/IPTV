package tv.luma
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

class Stream(val name:String,val group:String,val url:String,val epg:String="",val logo:String="")

fun logoUrl(base:String,value:String):String {
    if(value.isBlank() || value=="null")return ""
    return runCatching { URL(URL(base),value.trim()).takeIf { it.protocol in listOf("http","https") }?.toString().orEmpty() }.getOrDefault("")
}

fun playlist(base:String, lines:Sequence<String>):List<Stream> {
    val result=mutableListOf<Stream>()
    var logo=""
    val icon=Regex("""tvg-logo="([^"]+)"""",RegexOption.IGNORE_CASE)
    var epg=""
    val tag=Regex("""tvg-id="([^"]+)"""",RegexOption.IGNORE_CASE)
    var title=""
    var group=""
    val category=Regex("""group-title="([^"]*)"""",RegexOption.IGNORE_CASE)
    for(raw in lines){
        val line=raw.trim().removePrefix("\uFEFF")
        when {
            line.startsWith("#EXT-X-") -> return listOf(Stream("Live stream","HLS",base))
            line.startsWith("#EXTINF") -> {
                logo=logoUrl(base,icon.find(line)?.groupValues?.get(1).orEmpty())
                epg=tag.find(line)?.groupValues?.get(1).orEmpty()
                title=line.substringAfter(',',"").trim()
                group=category.find(line)?.groupValues?.get(1).orEmpty()
            }
            line.startsWith("#EXTGRP:")-> group=line.substringAfter(':')
            line.isBlank() || line.startsWith("#")->continue
            else -> {
                val link=runCatching { URL(URL(base),line) }.getOrNull() ?: continue
                if(link.protocol in listOf("http","https") && (title.isNotEmpty() || line.startsWith("http")))
                    result+=Stream(title.ifBlank { "Channel ${result.size+1}" },group.ifBlank { "Other" },link.toString(),epg,logo)
                logo=""
                epg=""
                title=""
                group=""
            }
        }
    }
    return result
}

fun fetch(url:String)=URL(url).also { require(it.protocol in listOf("https","http")) }
    .openConnection().apply { connectTimeout=12000; readTimeout=25000 }.getInputStream().bufferedReader()

fun playlistLogin(server:String):Map<String,String>{
    val url=URL(server)
    if(!url.path.endsWith("/get.php"))return emptyMap()
    val args=url.query.orEmpty().split("&").associate {
        it.substringBefore("=") to java.net.URLDecoder.decode(it.substringAfter("=",""),"UTF-8")
    }
    if(args["username"].isNullOrBlank() || args["password"].isNullOrBlank())return emptyMap()
    return args
}

fun loadSource(config:JSONObject):List<Stream>{
    val server=config.getString("server")
    val user=config.optString("user")
    if(user.isEmpty()) return fetch(server).useLines { lines->
        config.put("guideVersion",1)
        val header=Regex("""(?:x-tvg-url|url-tvg)="([^"]+)"""",RegexOption.IGNORE_CASE)
        playlist(server,lines.onEach { line->
            if(line.trim().startsWith("#EXTM3U"))header.find(line)?.let { config.put("autoXml",it.groupValues[1].substringBefore(",").trim()) }
        })
    }
    fun encode(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
    val root=server.trimEnd('/')
    val u=encode(user)
    val p=encode(config.getString("pass"))
    val api="$root/player_api.php?username=$u&password=$p"
    require(JSONObject(fetch(api).use { it.readText() }).getJSONObject("user_info").optInt("auth")==1)
    fun rows(action:String)=JSONArray(fetch("$api&action=$action").use { it.readText() })
    val groups=mutableMapOf<String,String>()
    val cats=rows("get_live_categories")
    repeat(cats.length()){
        val item=cats.getJSONObject(it)
        groups[item.optString("category_id")]=item.optString("category_name")
    }
    val live=rows("get_live_streams")
    return List(live.length()){
        val item=live.getJSONObject(it)
        Stream(item.getString("name"),groups[item.optString("category_id")]?:"Other",
            "$root/live/$u/$p/${item.getLong("stream_id")}.ts",item.optString("epg_channel_id").takeUnless { it=="null" }.orEmpty(),logoUrl(server,item.optString("stream_icon")))
    }
}
