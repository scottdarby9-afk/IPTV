package tv.luma

import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.*
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DecoderCounters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable fun MonitorPlayback(player:ExoPlayer,output:MutableStateFlow<PlaybackStats>){
    val view=LocalView.current
    DisposableEffect(player){
        onDispose { output.value=PlaybackStats() }
    }
    LaunchedEffect(player){
        var meter=PlaybackMeter()
        var counters:DecoderCounters?=null
        fun update(){
            meter.state(SystemClock.elapsedRealtime(),player.isPlaying,
                player.playWhenReady && player.playbackState==Player.STATE_BUFFERING)
        }
        val listener=object:Player.Listener{
            override fun onEvents(player:Player,events:Player.Events){
                if(events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)){
                    meter=PlaybackMeter()
                    counters=null
                    output.value=PlaybackStats("Tuning")
                }
                update()
            }
        }
        player.addListener(listener)
        try {
            while(true){
                update()
                val next=player.videoDecoderCounters
                next?.ensureUpdated()
                val format=player.videoFormat
                val state=when {
                    player.playerError!=null->"Playback error"
                    !player.playWhenReady->"Paused"
                    player.isPlaying->"Playing"
                    player.playbackState==Player.STATE_BUFFERING->"Buffering"
                    player.playbackState==Player.STATE_ENDED->"Ended"
                    else->"Waiting"
                }
                output.value=meter.sample(SystemClock.elapsedRealtime(),
                    next?.renderedOutputBufferCount,next?.droppedBufferCount ?: 0,
                    next!==counters,player.playWhenReady && player.playbackState in Player.STATE_BUFFERING..Player.STATE_READY)
                    .copy(state=state,sourceFps=format?.frameRate?.takeIf {it>0},
                        width=format?.width ?: 0,height=format?.height ?: 0,
                        codec=format?.sampleMimeType?.substringAfter('/'),bitrate=format?.bitrate ?: 0,
                        bufferedMs=player.totalBufferedDuration.coerceAtLeast(0),
                        refresh=view.display?.refreshRate ?: 0f)
                counters=next
                delay(1000)
            }
        } finally { player.removeListener(listener) }
    }
}

private fun Number.decimal()=String.format(Locale.UK,"%.1f",toDouble())
private fun Long.seconds()=(this/1000.0).decimal()+" s"

@Composable fun Diagnostics(stats:MutableStateFlow<PlaybackStats>){
    val s by stats.collectAsState()
    val unknown="—"
    Row(Modifier.fillMaxWidth().background(Color.White.copy(.06f),RoundedCornerShape(12.dp)).padding(14.dp),
        horizontalArrangement=Arrangement.SpaceBetween){
        Column {
            Text("Rendered FPS",fontSize=13.sp)
            Text(s.fps?.decimal() ?: unknown,color=mint,fontSize=28.sp)
        }
        Column {
            Text("Buffer ahead",fontSize=13.sp)
            Text(s.bufferedMs.seconds(),color=mint,fontSize=28.sp)
        }
        Text(s.state,color=if(s.state=="Playing")mint else Color(0xffffca85),fontSize=14.sp)
    }
    @Composable fun metric(title:String,value:String){
        Row(Modifier.fillMaxWidth().padding(vertical=3.dp)){
            Text(title,Modifier.weight(1f),fontSize=14.sp,color=Color(0xffb5c9ca))
            Text(value,fontSize=14.sp)
        }
    }
    val video=if(s.width>0 && s.height>0)"${s.width} × ${s.height}   "+s.codec.orEmpty().uppercase() else unknown
    metric("Video",video)
    metric("Source FPS",s.sourceFps?.decimal() ?: unknown)
    metric("Display refresh",if(s.refresh>0)s.refresh.decimal()+" Hz" else unknown)
    metric("Video bitrate",if(s.bitrate>0)(s.bitrate/1000000.0).decimal()+" Mbps" else unknown)
    metric("Rendered frames",s.rendered.toString())
    metric("Dropped frames",s.dropped.toString())
    metric("Rebuffering","${s.stalls} events   ·   "+s.stallMs.seconds())
    metric("Last 3 completed stalls",s.recent.joinToString("   ·   "){it.seconds()}.ifEmpty {unknown})
    Text("Updates every second. Totals reset when you tune a channel. A dash means no measurement is available.",
        color=Color(0xffb5c9ca),fontSize=12.sp,lineHeight=16.sp)
}
