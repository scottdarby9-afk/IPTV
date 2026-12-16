package tv.luma
import org.junit.Assert.*
import org.junit.Test

class PlaylistTest {
    val base="https://example.org/index.m3u8"
    @Test fun logos(){
        val s=playlist(base,sequenceOf("#EXTINF:-1 tvg-logo=\"/art/logo.png\",Channel 4","4.ts")).single()
        assertEquals("https://example.org/art/logo.png",s.logo)
        assertEquals("Channel 4",s.name)
        assertEquals("",logoUrl(base,"file:///private"))
    }
    @Test fun relative(){
        val s=playlist(base,sequenceOf("#EXTINF:-1 group-title=\"News\",One","a.ts")).single()
        assertEquals("News",s.group)
        assertEquals("One",s.name)
        assertEquals("https://example.org/a.ts",s.url)
    }
    @Test fun manifest(){ assertEquals(base,playlist(base,sequenceOf("#EXTM3U","#EXT-X-TARGETDURATION:4","1.ts")).single().url) }
    @Test fun rejectLocal(){ assertTrue(playlist(base,sequenceOf("#EXTINF:-1,Local","file:///private")).isEmpty()) }
}
