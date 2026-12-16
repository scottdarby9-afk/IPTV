package tv.luma
import android.os.Bundle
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
                Surface(Modifier.fillMaxSize()){ Dashboard(guide) }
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

@Composable fun Dashboard(vm:Guide){
    androidx.lifecycle.compose.LifecycleStartEffect(vm){
        if(vm.current.value.isNotBlank())vm.refreshGuide()
        onStopOrDispose { }
    }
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
    val cog=remember { FocusRequester() }
    fun id(s:Stream)=listOf(profile,s.group,s.name).joinToString("\u0000")
    val visible=remember(all,group,favourites,stars,profile){
        all.filter { (group==null || it.group==group) && (!favourites || id(it) in stars) }
    }
    val groups=remember(all){all.map { it.group }.distinct()}
    val channel=remember(tuned,all){
        val last=tuned
        all.firstOrNull { it===last || last!=null && it.name==last.name && it.group==last.group } ?: all.firstOrNull()
    }
    LaunchedEffect(profile){if(profile.isNotEmpty())settings=false}
    BackHandler(!full && !settings && (group!=null || favourites)){
        group=null; favourites=false
    }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xff163034),Color(0xff10171c),Color(0xff080e13))))){
        if(channel!=null){
            Cinema(channel,full,Modifier.align(Alignment.TopEnd).fillMaxWidth(.68f).height(198.dp),
                { step->
                    val pool=if(channel in visible)visible else all
                    tuned=pool[(pool.indexOf(channel)+step+pool.size)%pool.size]
                }){full=false}
        }
        if(!full){
            if(channel==null){
                Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally){
                    Text("L U M A",fontSize=32.sp,color=mint)
                    if(status.isNotBlank())Text(status)
                    else Action("Connect a provider"){settings=true}
                }
            } else {
                Box(Modifier.fillMaxWidth().height(202.dp)
                    .background(Brush.horizontalGradient(0f to Color(0xff0b191e),.33f to Color(0xff0b191e),.54f to Color(0xcf0b191e),.80f to Color(0x180b191e),1f to Color.Transparent))
                    .background(Brush.verticalGradient(0f to Color.Transparent,.60f to Color.Transparent,1f to Color(0xff111d22))))
                Box(Modifier.fillMaxSize().padding(top=198.dp).background(Brush.linearGradient(
                    listOf(Color(0xff111d22),Color(0xff10171c),Color(0xff080e13)))))
                Column(Modifier.fillMaxSize().padding(horizontal=22.dp).padding(bottom=10.dp)
                    .onPreviewKeyEvent {
                        if(it.type==KeyEventType.KeyDown && it.key==Key.Menu){settings=true;true}else false
                    }){
                    key(group,favourites,schedule){
                        schedule?.let { source->
                            Timeline(visible,source,{id(it) in stars},{vm.toggle(id(it),id(it) in stars)},cog,channel){
                                tuned=visible[it];full=true
                            }
                        }
                    }
                }
            }
            var hot by remember { mutableStateOf(false) }
            Box(Modifier.align(Alignment.BottomStart).padding(start=8.dp,bottom=10.dp).size(42.dp)
                .focusRequester(cog).onFocusChanged { hot=it.isFocused }
                .background(if(hot)mint else Color.White.copy(.07f),RoundedCornerShape(14.dp))
                .semantics { contentDescription="Settings" }.clickable {settings=true},contentAlignment=Alignment.Center){
                Icon(Icons.Default.Settings,null,tint=if(hot)Color.Black else Color.White)
            }
            if(visible.isEmpty() && all.isNotEmpty())LaunchedEffect(Unit){cog.requestFocus()}
        }
        if(settings){
            var categories by remember { mutableStateOf(false) }
            Dialog(onDismissRequest={if(categories)categories=false else settings=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
                val first=remember { FocusRequester() }
                val slide=remember { Animatable(1f) }
                LaunchedEffect(Unit){slide.animateTo(0f,tween(180))}
                LaunchedEffect(categories){first.requestFocus()}
                Box(Modifier.fillMaxSize().background(Color.Black.copy(.46f))){
                    Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(476.dp)
                        .graphicsLayer { translationX=size.width*slide.value }
                        .background(Color(0xff101c21)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text(if(categories)"Categories" else "Settings",Modifier.weight(1f),fontSize=27.sp)
                            Action(if(categories)"Back" else "Close",Modifier.focusRequester(first)){
                                if(categories)categories=false else settings=false
                            }
                        }
                        if(status.isNotEmpty())Text(status,color=mint,fontSize=14.sp)
                        if(categories){
                            LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)){
                                item { Action(if(!favourites && group==null)"✓ All channels" else "All channels",Modifier.fillMaxWidth()){
                                    group=null;favourites=false;settings=false
                                } }
                                item { Action(if(favourites)"✓ Favourites" else "Favourites",Modifier.fillMaxWidth()){
                                    group=null;favourites=true;settings=false
                                } }
                                items(groups){ g->Action(if(group==g)"✓ $g" else g,Modifier.fillMaxWidth()){
                                    group=g;favourites=false;settings=false
                                } }
                            }
                        } else {
                            if(profile.isNotBlank())Action("Categories    ·    "+(if(favourites)"Favourites" else group?:"All channels"),Modifier.fillMaxWidth()){categories=true}
                            key(schedule,profile){ Setup(profile,vm,schedule) }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun Setup(profile:String,vm:Guide,source:Schedule?){
    val days by vm.days.collectAsState()
    var form by remember(profile){mutableStateOf(if(profile.isEmpty())"provider" else "")}
    var xtream by remember {mutableStateOf(false)}
    val fields=remember(form){mutableStateListOf("","","","","")}
    val empty=remember { kotlinx.coroutines.flow.MutableStateFlow("") }
    val status by (source?.status ?: empty).collectAsState()
    fun valid(value:String)=value.trim().matches(Regex("https?://.+"))
    @Composable fun field(i:Int,title:String){
        OutlinedTextField(fields[i],{fields[i]=it},Modifier.fillMaxWidth(),singleLine=true,label={Text(title)},
            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=if(i==0)KeyboardType.Text else KeyboardType.Password),
            visualTransformation=if(i==0)VisualTransformation.None else PasswordVisualTransformation())
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(6.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(form==""){
            Column(Modifier.fillMaxWidth().background(Color.White.copy(.06f),RoundedCornerShape(16.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("Active provider",color=mint)
                Text(profile+"   ·   "+if(source?.m3u==true)"M3U" else "Xtream Codes",fontSize=21.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Action("Refresh"){vm.connect(profile,refresh=true)}
                    Action("Replace"){form="provider"}
                }
            }
            Column(Modifier.fillMaxWidth().background(Color.White.copy(.06f),RoundedCornerShape(16.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("TV guide   ·   "+status,color=mint)
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    listOf(3,7).forEach { n-> Action(if(n==days)"✓ $n days" else "$n days"){if(n!=days)vm.duration(n)} }
                    }
                Action("Refresh guide"){vm.refreshGuide()}
                if(source?.m3u==true)Action(if(source.attached)"Edit secondary XMLTV" else "Add secondary XMLTV"){form="xml"}
            }
        } else {
            if(profile.isNotEmpty())Action("Cancel"){form=""}
            if(form=="xml"){
                Text("Secondary XMLTV",color=mint)
                Text("Fills gaps in the playlist guide. Channel IDs must match.")
                field(4,"XMLTV or XMLTV.gz URL")
                if(valid(fields[4]))Action("Save XMLTV"){vm.connect(profile,xml=fields[4].trim());form=""}
                if(source?.attached==true)Action("Detach secondary XMLTV"){vm.connect(profile,xml="");form=""}
            } else {
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Action(if(!xtream)"✓ M3U" else "M3U"){xtream=false}
                    Action(if(xtream)"✓ Xtream Codes" else "Xtream Codes"){xtream=true}
                }
                field(0,"Provider name")
                field(1,if(xtream)"Server URL" else "Playlist URL")
                if(xtream){ field(2,"Username"); field(3,"Password") }
                else field(4,"Secondary XMLTV URL (optional)")
                if(fields[1].startsWith("http:") || fields[4].startsWith("http:"))Text("HTTP is unencrypted. Prefer HTTPS.")
                if(fields[0].isNotBlank() && fields[0].trim()!="Demo" && valid(fields[1]) &&
                    (if(xtream)fields[2].isNotEmpty() && fields[3].isNotEmpty() else fields[4].isBlank() || valid(fields[4]))){
                    Action(if(profile.isEmpty())"Connect" else "Connect and replace"){
                        vm.connect(fields[0].trim(),JSONObject().put("server",fields[1].trim())
                            .put("user",if(xtream)fields[2] else "").put("pass",if(xtream)fields[3] else "")
                            .put("secondary",if(xtream)"" else fields[4].trim()))
                        if(profile.isNotBlank())form=""
                    }
                }
            }
        }
    }
}
