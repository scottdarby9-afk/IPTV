package tv.luma
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

class Stream(val name:String,val group:String,val url:String)

fun playlist(base:String, lines:Sequence<String>):List<Stream> {
    val result=mutableListOf<Stream>()
    var title=""
    var group=""
    val category=Regex("""group-title="([^"]*)"""",RegexOption.IGNORE_CASE)
    for(raw in lines){
        val line=raw.trim().removePrefix("\uFEFF")
        when {
            line.startsWith("#EXT-X-") -> return listOf(Stream("Live stream","HLS",base))
            line.startsWith("#EXTINF") -> {
                title=line.substringAfter(',',"").trim()
                group=category.find(line)?.groupValues?.get(1).orEmpty()
            }
            line.startsWith("#EXTGRP:")-> group=line.substringAfter(':')
            line.isBlank() || line.startsWith("#")->continue
            else -> {
                val link=runCatching { URL(URL(base),line) }.getOrNull() ?: continue
                if(link.protocol in listOf("http","https") && (title.isNotEmpty() || line.startsWith("http")))
                    result+=Stream(title.ifBlank { "Channel ${result.size+1}" },group.ifBlank { "Other" },link.toString())
                title=""
                group=""
            }
        }
    }
    return result
}

private fun fetch(url:String)=URL(url).also { require(it.protocol in listOf("https","http")) }
    .openConnection().apply { connectTimeout=12000; readTimeout=25000 }.getInputStream().bufferedReader()

fun loadSource(config:JSONObject):List<Stream>{
    val server=config.getString("server")
    if(server=="demo") return listOf(
        Stream("Big Buck Bunny","Blender Foundation","https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"),
        Stream("Sintel","Blender Foundation","https://storage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"))
    val user=config.optString("user")
    if(user.isEmpty()) return fetch(server).useLines { playlist(server,it) }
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
            "$root/live/$u/$p/${item.getLong("stream_id")}.ts")
    }
}
