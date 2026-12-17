package tv.luma
import org.junit.Assert.*
import org.junit.Test

class PlaybackMeterTest {
    @Test fun frameRateUsesElapsedTime(){
        val meter=PlaybackMeter()
        assertNull(meter.sample(0,10,1,true,true).fps)
        val next=meter.sample(1200,70,3,false,true)
        assertEquals(50.0,next.fps!!,0.001)
        assertEquals(3L,next.dropped)
        val replacement=meter.sample(2200,5,1,true,true)
        assertNull(replacement.fps)
        assertEquals(75L,replacement.rendered)
        assertEquals(4L,replacement.dropped)
    }
    @Test fun excludesStartupAndTracksStalls(){
        val meter=PlaybackMeter()
        meter.state(0,false,true)
        meter.state(1000,true,false)
        meter.state(2000,false,true)
        meter.state(2100,false,true)
        val active=meter.sample(2400,null,0,false,false)
        assertEquals(1,active.stalls)
        assertEquals(400L,active.stallMs)
        meter.state(2600,true,false)
        assertEquals(listOf(600L),meter.sample(2800,null,0,false,false).recent)
    }
    @Test fun pauseDoesNotDistortRate(){
        val meter=PlaybackMeter()
        meter.sample(0,20,0,true,true)
        assertNull(meter.sample(1000,20,0,false,false).fps)
        assertNull(meter.sample(6000,20,0,false,true).fps)
        assertEquals(0.0,meter.sample(7000,20,0,false,true).fps!!,0.001)
    }
}
