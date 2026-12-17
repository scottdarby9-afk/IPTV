package tv.luma

data class PlaybackStats(
    val state:String="Waiting for a stream",
    val fps:Double?=null,
    val sourceFps:Float?=null,
    val rendered:Long=0,
    val dropped:Long=0,
    val bufferedMs:Long=0,
    val width:Int=0,
    val height:Int=0,
    val codec:String?=null,
    val bitrate:Int=0,
    val refresh:Float=0f,
    val stalls:Int=0,
    val stallMs:Long=0,
    val recent:List<Long> = emptyList()
)

class PlaybackMeter {
    private var previous:Long?=null
    private var frames=0
    private var drops=0
    private var rendered=0L
    private var dropped=0L
    private var started=false
    private var bufferingSince:Long?=null
    private var total=0L
    private var count=0
    private val history=mutableListOf<Long>()

    fun state(now:Long,playing:Boolean,buffering:Boolean){
        if(playing)started=true
        if(buffering && started){
            if(bufferingSince==null){bufferingSince=now;count++}
        }else{
            bufferingSince?.let {
                val duration=(now-it).coerceAtLeast(0)
                total+=duration
                history.add(0,duration)
                if(history.size>3)history.removeAt(3)
            }
            bufferingSince=null
        }
    }

    fun sample(now:Long,current:Int?,lost:Int,reset:Boolean,active:Boolean):PlaybackStats{
        val before=previous
        val delta=if(current==null)0 else if(reset || current<frames)current else current-frames
        val elapsed=if(before==null)0 else now-before
        val fps=if(active && current!=null && !reset && current>=frames && elapsed>0)
            delta*1000.0/elapsed else null
        if(current!=null){
            rendered+=delta
            dropped+=if(reset || lost<drops)lost else lost-drops
            frames=current
            drops=lost
        }
        previous=if(active && current!=null)now else null
        return PlaybackStats(fps=fps,rendered=rendered,dropped=dropped,stalls=count,
            stallMs=total+(bufferingSince?.let {now-it} ?: 0L),recent=history.toList())
    }
}
