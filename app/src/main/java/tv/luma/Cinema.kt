package tv.luma
import android.view.KeyEvent as K
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable fun Cinema(stream:Stream,full:Boolean,tuned:Boolean,prefs:TvOptions,stats:kotlinx.coroutines.flow.MutableStateFlow<PlaybackStats>,preview:Modifier,switch:(Int)->Unit,close:()->Unit){
    val context=LocalContext.current
    val focus=remember { FocusRequester() }
    val player=remember { ExoPlayer.Builder(context).build().apply { volume=0f } }
    MonitorPlayback(player,stats)
    var failed by remember { mutableStateOf(false) }
    var show by remember(stream){ mutableStateOf(true) }
    var paused by remember { mutableStateOf(false) }
    BackHandler(full) { close() }
    DisposableEffect(player){
        val listener=object:Player.Listener {
            override fun onPlayerError(error:PlaybackException){ failed=true }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LifecycleResumeEffect(player){
        if(!paused)player.play()
        onPauseOrDispose { player.pause() }
    }
    LaunchedEffect(full,tuned,prefs.guideAudio){
        player.volume=prefs.volume(full,tuned)
    }
    LaunchedEffect(prefs.captions){
        player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT,!prefs.captions).build()
    }
    LaunchedEffect(full){
        if(full){focus.requestFocus();show=true}
    }
    LaunchedEffect(stream,full){
        if(!full)delay(450)
        if(player.currentMediaItem?.localConfiguration?.uri?.toString()==stream.url && !failed)return@LaunchedEffect
        failed=false
        paused=false
        player.setMediaItem(MediaItem.fromUri(stream.url))
        player.prepare()
        player.play()
    }
    LaunchedEffect(show,stream,full){ if(show){ delay(3800); show=false } }
    Box((if(full)Modifier.fillMaxSize() else preview).background(Color.Black).focusRequester(focus).onPreviewKeyEvent {
        val event=it.nativeKeyEvent
        if(event.action!=K.ACTION_DOWN) return@onPreviewKeyEvent false
        when(event.keyCode){
            K.KEYCODE_DPAD_UP->switch(1)
            K.KEYCODE_DPAD_DOWN->switch(-1)
            K.KEYCODE_DPAD_CENTER,K.KEYCODE_ENTER->if(failed){ failed=false; player.prepare(); player.play(); paused=false } else show=!show
            K.KEYCODE_MEDIA_PLAY_PAUSE,K.KEYCODE_MEDIA_PLAY,K.KEYCODE_MEDIA_PAUSE->{
                paused=when(event.keyCode){ K.KEYCODE_MEDIA_PLAY->false; K.KEYCODE_MEDIA_PAUSE->true; else->!paused }
                player.playWhenReady=!paused
            }
            else->return@onPreviewKeyEvent false
        }
        true
    }.focusable(enabled=full)){
        AndroidView(factory={ PlayerView(it).apply { useController=false; isFocusable=false; this.player=player; keepScreenOn=true } },update={ it.resizeMode=if(full && !prefs.zoom) androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT else androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM },modifier=Modifier.fillMaxSize())
        if(!full && failed)Text("Preview unavailable",Modifier.align(Alignment.CenterEnd).padding(end=26.dp),color=mint,fontSize=13.sp)
        if(full && (show || failed || paused)) Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xda101620)).padding(32.dp)){
            Text(stream.group,color=mint)
            Text(stream.name,fontSize=26.sp)
            Text(if(failed)"Stream unavailable   •   Select to retry" else if(paused)"Paused" else "↑ ↓   Change channel     •     Back to browse")
        }
    }
}
