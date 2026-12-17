package tv.luma
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    @Test fun playlistCredentials(){
        assertEquals("a+b",playlistLogin("https://example.org/get.php?password=a%2Bb&username=test")["password"])
        assertTrue(playlistLogin("https://example.org/custom.m3u").isEmpty())
    }
    @Test fun cacheHorizon(){
        val start=stamp("202612161200 +0000")!!
        assertEquals(3*48*HALF,horizon(start,3)-start)
        assertEquals(7*48*HALF,horizon(start,7)-start)
        assertNotEquals(dayKey(start),dayKey(horizon(start,1)))
    }
    @Test fun scrolling(){
        val end=HALF*20
        assertEquals(HALF,shiftGuide(0,0,end,true))
        assertEquals(0L,shiftGuide(HALF,0,end,false))
        assertEquals(0L,shiftGuide(0,0,end,false))
        assertEquals(end,shiftGuide(end,0,end,true))
    }
    @Test fun onAirUsesLiveClock(){
        val shows=listOf(Show(100,200,"First","Synopsis"),Show(200,300,"Next",""))
        assertNull(shows.onAir(99))
        assertEquals("Synopsis",shows.onAir(100)?.description)
        assertEquals("Next",shows.onAir(200)?.title)
        assertNull(shows.onAir(300))
        assertNull(emptyList<Show>().onAir(100))
    }
    @Test fun offsets(){
        assertEquals(3600000L,stamp("20261025013000 +0000")!!-stamp("20261025013000 +0100")!!)
        assertEquals(0L,stamp("197001010000")!!)
    }
    @Test fun gaps(){
        val rows=window(listOf(Show(8,15,"B",""),Show(-1,4,"A","")),0,10)
        assertEquals(listOf("A","","B"),rows.map { it.title })
        assertEquals(10L,rows.sumOf { it.end-it.start })
    }
    @Test fun channelId(){
        assertEquals("bbc.uk",playlist("https://example.org",sequenceOf("#EXTINF:-1 tvg-id=\"bbc.uk\",BBC","1.ts")).single().epg)
    }
}
