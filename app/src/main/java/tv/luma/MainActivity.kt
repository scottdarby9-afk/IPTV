package tv.luma
import android.os.Bundle
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.viewModels
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.draw.clip
import org.json.JSONObject
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.*
import androidx.compose.ui.input.key.*
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings

val mint=Color(0xff80f5cd)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MainActivity:ComponentActivity(){
    private val guide by viewModels<Guide>()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        androidx.media3.common.util.Log.setLogLevel(androidx.media3.common.util.Log.LOG_LEVEL_OFF)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme(primary=mint)){
                Surface(Modifier.fillMaxSize()){ Dashboard(guide) { finishAndRemoveTask() } }
            }
        }
    }
}

@Composable fun Action(label:String,mod:Modifier=Modifier,click:()->Unit){
    var focused by remember { mutableStateOf(false) }
    Box(mod.heightIn(min=42.dp).clip(RoundedCornerShape(12.dp))
        .background(if(focused) mint else Color(0xff26343e))
        .onFocusChanged { focused=it.isFocused }.clickable(onClick=click)
        .padding(horizontal=14.dp,vertical=9.dp),contentAlignment=Alignment.CenterStart){
        androidx.tv.material3.Text(label,color=if(focused) Color.Black else Color.White,
            maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable fun Dashboard(vm:Guide,exit:()->Unit){
    androidx.lifecycle.compose.LifecycleStartEffect(vm){
        if(vm.current.value.isNotBlank())vm.refreshGuide()
        onStopOrDispose { }
    }
    val stats=remember { kotlinx.coroutines.flow.MutableStateFlow(PlaybackStats()) }
    val prefs by vm.options.collectAsState()
    val stars by vm.stars.collectAsState(emptySet())
    val all by vm.channels.collectAsState()
    val profile by vm.current.collectAsState()
    val status by vm.message.collectAsState()
    val schedule by vm.guide.collectAsState()
    var full by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var group by remember(profile){ mutableStateOf<String?>(null) }
    var favourites by remember(profile){ mutableStateOf(false) }
    var tuned by remember(profile){ mutableStateOf<Stream?>(null) }
    val rail=remember { FocusRequester() }
    val grid=remember { FocusRequester() }
    var options by remember { mutableStateOf<Stream?>(null) }
    val hidden by vm.hidden.collectAsState()
    fun hiddenKey(s:Stream)=listOf(profile,s.group,s.name).joinToString(""){"${it.length}:$it"}
    fun id(s:Stream)=listOf(profile,s.group,s.name).joinToString("\u0000")
    val visible=remember(all,group,favourites,stars,profile,hidden){
        all.filter { (hidden.isEmpty() || hiddenKey(it) !in hidden) && (group==null || it.group==group) && (!favourites || id(it) in stars) }
    }
    val unhidden=remember(all,hidden,profile){if(hidden.isEmpty())all else all.filterNot {hiddenKey(it) in hidden}}
    val groups=remember(all){all.map { it.group }.distinct()}
    val channel=remember(tuned,unhidden){
        val last=tuned
        unhidden.firstOrNull { it===last || last!=null && it.name==last.name && it.group==last.group } ?: unhidden.firstOrNull()
    }
    LaunchedEffect(profile){if(profile.isNotEmpty())settings=false}
    var confirmExit by remember { mutableStateOf(false) }
    BackHandler(!full){
        when {
            confirmExit -> confirmExit=false
            options!=null -> options=null
            settings -> settings=false
            group!=null || favourites -> { group=null; favourites=false }
            else -> confirmExit=true
        }
    }
    if(confirmExit){
        ExitPrompt(stay={confirmExit=false},exit=exit)
    }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xff163034),Color(0xff10171c),Color(0xff080e13))))){
        if(channel!=null){
            Cinema(channel,full,tuned!=null,prefs,stats,schedule,Modifier.align(Alignment.TopEnd).fillMaxWidth(.51f).height(233.dp),
                { step->
                    val pool=if(channel in visible)visible else unhidden
                    tuned=pool[(pool.indexOf(channel)+step+pool.size)%pool.size]
                }){full=false}
        }
        if(!full){
            if(channel==null){
                Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally){
                    Text("L U M A",fontSize=32.sp,color=mint)
                    if(status.isNotBlank())Text(status)
                    else Action(if(all.isEmpty())"Connect a provider" else "Manage hidden channels"){settings=true}
                }
            } else {
                Box(Modifier.fillMaxWidth().height(234.dp)
                    .background(Brush.horizontalGradient(0f to Color(0xff0b191e),.49f to Color(0xff0b191e),.59f to Color(0xd90b191e),.76f to Color(0x370b191e),1f to Color.Transparent))
                    .background(Brush.verticalGradient(0f to Color.Transparent,.47f to Color.Transparent,.75f to Color(0x99111d22),.92f to Color(0xf5111d22),1f to Color(0xff111d22))))
                Box(Modifier.fillMaxSize().padding(top=233.dp).background(Brush.linearGradient(
                    listOf(Color(0xff111d22),Color(0xff10171c),Color(0xff080e13)))))
                Column(Modifier.fillMaxSize().padding(start=72.dp,end=20.dp,bottom=10.dp)
                    .onPreviewKeyEvent {
                        if(it.type==KeyEventType.KeyDown && it.key==Key.Menu){settings=true;true}else false
                    }){
                    key(group,favourites,schedule){
                        schedule?.let { source->
                            Timeline(visible,source,{options=it},rail,grid,channel,prefs){
                                tuned=visible[it];full=true
                            }
                        }
                    }
                }
            }
            LumaRail(rail,grid,favourites,visible.isNotEmpty(),{
                if(!favourites && group==null && visible.isNotEmpty())grid.requestFocus()
                group=null; favourites=false
            },{
                if(favourites && visible.isNotEmpty())grid.requestFocus()
                group=null; favourites=true
            }){settings=true}
            if(visible.isEmpty() && all.isNotEmpty())LaunchedEffect(Unit){rail.requestFocus()}
        }
        options?.let { ch->
            val first=remember { FocusRequester() }
            Dialog(onDismissRequest={options=null}){
                LaunchedEffect(Unit){first.requestFocus()}
                Column(Modifier.width(344.dp).background(Color(0xff102126),RoundedCornerShape(18.dp)).padding(22.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)){
                    Text(ch.name,fontSize=20.sp,color=mint,maxLines=2)
                    val saved=id(ch) in stars
                    Action(if(saved)"Remove from Favourites" else "Add to Favourites",Modifier.fillMaxWidth().focusRequester(first)){
                        vm.toggle(id(ch),saved);options=null
                    }
                    Action(if(hiddenKey(ch) in hidden)"Show channel" else "Hide channel",Modifier.fillMaxWidth()){
                        vm.toggleHidden(hiddenKey(ch));options=null
                    }
                    Action("Cancel",Modifier.fillMaxWidth()){options=null}
                }
            }
        }
        if(settings){
            TvSettings(vm,stats,profile,schedule,groups,group,all.filter {hiddenKey(it) in hidden},
                {vm.toggleHidden(hiddenKey(it))},
                {group=it;favourites=false;settings=false},
                {settings=false})
        }
    }
}

@OptIn(ExperimentalFoundationApi::class,ExperimentalLayoutApi::class)
@Composable fun ConnectionForm(profile:String,vm:Guide,source:Schedule?,form:String,back:()->Unit){
    var xtream by remember {mutableStateOf(false)}
    val fields=remember(form){mutableStateListOf("","","","","")}
    var editing by remember { mutableIntStateOf(-1) }
    val xml=form=="xml"
    val order=providerFieldOrder(xml,xtream)
    val targets=remember { List(5){ FocusRequester() } }
    val types=remember { List(2){ FocusRequester() } }
    val submit=remember { FocusRequester() }
    val keyboard=LocalSoftwareKeyboardController.current
    fun valid(value:String)=value.trim().matches(Regex("https?://.+"))
    val ready=if(xml)valid(fields[4]) else fields[0].isNotBlank() && fields[0].trim()!="Demo" && valid(fields[1]) &&
        (if(xtream)fields[2].isNotEmpty() && fields[3].isNotEmpty() else fields[4].isBlank() || valid(fields[4]))
    val hasAction=ready || (xml && source?.attached==true)
    @Composable fun field(i:Int,title:String){
        val index=order.indexOf(i)
        val previous=order.getOrNull(index-1)?.let { targets[it] }
            ?: if(xml)FocusRequester.Default else types[if(xtream)1 else 0]
        val next=order.getOrNull(index+1)?.let { targets[it] }
            ?: if(hasAction)submit else FocusRequester.Default
        val password=i==3
        val editor=remember { FocusRequester() }
        val bring=remember { BringIntoViewRequester() }
        var hot by remember { mutableStateOf(false) }
        val scope=rememberCoroutineScope()
        fun move(to:FocusRequester){
            keyboard?.hide()
            editing=-1
            scope.launch {
                withFrameNanos { }
                if(to==FocusRequester.Default)targets[i].requestFocus() else to.requestFocus()
            }
        }
        if(editing!=i){
            LaunchedEffect(hot){ if(hot)bring.bringIntoView() }
            Column(Modifier.fillMaxWidth().bringIntoViewRequester(bring).focusRequester(targets[i])
                .focusProperties {up=previous;down=next}
                .onFocusChanged {hot=it.isFocused}
                .border(if(hot)2.dp else 1.dp,if(hot)mint else Color.White.copy(.32f),RoundedCornerShape(8.dp))
                .clickable {editing=i}.padding(horizontal=14.dp,vertical=8.dp)){
                Text(title,fontSize=12.sp,color=if(hot)mint else Color.LightGray)
                Text(when {
                    fields[i].isBlank()->"Select to enter"
                    password->"•".repeat(fields[i].length)
                    else->fields[i]
                },fontSize=15.sp,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color=if(fields[i].isEmpty())Color.Gray else Color.White)
            }
            return
        }
        var opened by remember { mutableStateOf(false) }
        val imeVisible=WindowInsets.isImeVisible
        LaunchedEffect(Unit){
            editor.requestFocus()
            withFrameNanos { }
            keyboard?.show()
        }
        LaunchedEffect(imeVisible){
            if(imeVisible){opened=true;bring.bringIntoView()}
            else if(opened && editing==i)move(targets[i])
        }
        BackHandler { move(targets[i]) }
        OutlinedTextField(fields[i],{fields[i]=it},
            Modifier.fillMaxWidth().bringIntoViewRequester(bring).focusRequester(editor)
                .focusProperties { up=previous;down=next }
                .onPreviewKeyEvent { event->
                    when(event.key){
                        Key.DirectionDown,Key.DirectionUp->{
                            val to=if(event.key==Key.DirectionUp)previous else next
                            if(to==FocusRequester.Default)false
                            else {
                                if(event.type==KeyEventType.KeyDown)move(to)
                                true
                            }
                        }
                        Key.DirectionCenter,Key.Enter,Key.NumPadEnter->{
                            if(event.type==KeyEventType.KeyUp)move(next)
                            true
                        }
                        else->false
                    }
                },singleLine=true,label={Text(title)},
            keyboardOptions=KeyboardOptions(
                keyboardType=when(i){1,4->KeyboardType.Uri;3->KeyboardType.Password;else->KeyboardType.Text},
                autoCorrectEnabled=false,showKeyboardOnFocus=true,
                imeAction=if(index<order.lastIndex)ImeAction.Next else ImeAction.Done),
            keyboardActions=KeyboardActions(onNext={move(next)},onDone={move(next)}),
            visualTransformation=if(password)PasswordVisualTransformation() else VisualTransformation.None)
    }
    Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(6.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(form=="xml"){
                Text("Secondary XMLTV",color=mint)
                Text("Fills gaps in the playlist guide. Channel IDs must match.")
                field(4,"XMLTV or XMLTV.gz URL")
                if(ready)Action("Save XMLTV",Modifier.focusRequester(submit)){vm.connect(profile,xml=fields[4].trim());back()}
                if(source?.attached==true)Action("Detach secondary XMLTV",if(!ready)Modifier.focusRequester(submit) else Modifier){vm.connect(profile,xml="");back()}
            } else {
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Action(if(!xtream)"✓ M3U" else "M3U",Modifier.focusRequester(types[0]).focusProperties { down=targets[0] }){xtream=false}
                    Action(if(xtream)"✓ Xtream Codes" else "Xtream Codes",Modifier.focusRequester(types[1]).focusProperties { down=targets[0] }){xtream=true}
                }
                field(0,"Provider name")
                field(1,if(xtream)"Server URL" else "Playlist URL")
                if(xtream){ field(2,"Username"); field(3,"Password") }
                else field(4,"Secondary XMLTV URL (optional)")
                if(fields[1].startsWith("http:") || fields[4].startsWith("http:"))Text("HTTP is unencrypted. Prefer HTTPS.")
                if(ready){
                    Action(if(profile.isEmpty())"Connect" else "Connect and replace",Modifier.focusRequester(submit).focusProperties { up=targets[order.last()] }){
                        vm.connect(fields[0].trim(),JSONObject().put("server",fields[1].trim())
                            .put("user",if(xtream)fields[2] else "").put("pass",if(xtream)fields[3] else "")
                            .put("secondary",if(xtream)"" else fields[4].trim()))
                        if(profile.isNotBlank())back()
                    }
                }
            }
    }
}

@Composable private fun ExitPrompt(stay:()->Unit,exit:()->Unit){
    val first=remember { FocusRequester() }
    Dialog(onDismissRequest=stay){
        LaunchedEffect(Unit){first.requestFocus()}
        val shape=RoundedCornerShape(20.dp)
        Column(Modifier.width(380.dp).background(Color(0xff101e23),shape)
            .border(1.dp,Color.White.copy(.12f),shape).padding(26.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)){
            Text("L U M A",color=mint,fontSize=14.sp)
            Text("Would you like to exit?",fontSize=24.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Action("Stay",Modifier.weight(1f).focusRequester(first),stay)
                Action("Exit",Modifier.weight(1f),exit)
            }
        }
    }
}
