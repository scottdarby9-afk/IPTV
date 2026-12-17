package tv.luma
import org.junit.Assert.*
import org.junit.Test

class ControlsTest {
    @Test fun fieldNavigation(){
        assertEquals(listOf(0,1,4),providerFieldOrder(false,false))
        assertEquals(listOf(0,1,2,3),providerFieldOrder(false,true))
        assertEquals(listOf(4),providerFieldOrder(true,false))
    }
    @Test fun holdAndRepeat(){
        val key=SelectPress()
        key.down(0,false)
        key.down(370,false)
        assertEquals(SelectAction.MENU,key.release(600,400,false))
        assertEquals(SelectAction.NONE,key.release(601,400,false))
        key.down(700,true)
        assertEquals(SelectAction.MENU,key.release(701,400,false))
    }
    @Test fun shortAndCancelled(){
        val key=SelectPress()
        key.down(10,false)
        assertEquals(SelectAction.PLAY,key.release(100,400,false))
        key.down(110,false)
        assertEquals(SelectAction.NONE,key.release(900,400,true))
    }
    @Test fun guideVolume(){
        val prefs=TvOptions()
        assertEquals(0f,prefs.volume(false,false),0f)
        assertEquals(1f,prefs.volume(false,true),0f)
        assertEquals(0f,prefs.copy(guideAudio=false).volume(false,true),0f)
        assertEquals(1f,prefs.copy(guideAudio=false).volume(true,true),0f)
    }
}
