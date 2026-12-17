package tv.luma

enum class SelectAction { NONE, PLAY, MENU }

// Wait for release so a held OK key cannot also activate the first menu item.
class SelectPress {
    private var start:Long?=null
    private var long=false
    fun down(time:Long,isLong:Boolean){
        if(start==null)start=time
        long=long || isLong
    }
    fun cancel(){ start=null;long=false }
    fun release(time:Long,threshold:Long,cancelled:Boolean):SelectAction {
        val first=start ?: return SelectAction.NONE
        val held=long || time-first>=threshold
        cancel()
        return when {
            cancelled->SelectAction.NONE
            held->SelectAction.MENU
            else->SelectAction.PLAY
        }
    }
}

data class TvOptions(
    val guideAudio:Boolean=true,
    val zoom:Boolean=false,
    val captions:Boolean=false,
    val logos:Boolean=true,
    val marker:Boolean=true,
    val compact:Boolean=false,
    val clock24:Boolean=true
){
    fun volume(full:Boolean,tuned:Boolean)=if(full || (tuned && guideAudio))1f else 0f
}

fun providerFieldOrder(xml:Boolean,xtream:Boolean)=when {
    xml->listOf(4)
    xtream->listOf(0,1,2,3)
    else->listOf(0,1,4)
}
