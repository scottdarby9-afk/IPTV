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
    var preview by remember { mutableStateOf<Stream?>(null) }
    var pos by remember { mutableStateOf(IntOffset.Zero) }
    androidx.lifecycle.compose.LifecycleStartEffect(vm){
        if(vm.current.value.isNotBlank())vm.refreshGuide()
        onStopOrDispose { }
    }
    val stars by vm.stars.collectAsState(emptySet())
    val all by vm.channels.collectAsState()
    val profile by vm.current.collectAsState()
    val status by vm.message.collectAsState()
    var page by remember { mutableIntStateOf(2) }
    var group by remember { mutableStateOf<String?>(null) }
    val schedule by vm.guide.collectAsState()
    var playing by remember { mutableIntStateOf(-1) }
    var expanded by remember { mutableStateOf(false) }
    val width=if(expanded) 178.dp else 88.dp
    val focus=remember { FocusRequester() }
    fun id(s:Stream)=listOf(profile,s.group,s.name).joinToString("\u0000")
    val visible=remember(all,group,page,stars,profile){
        all.filter { (group==null || it.group==group) && (page!=1 || id(it) in stars) }
    }
    LaunchedEffect(profile){ if(profile.isNotBlank()){ page=0; group=null } }
    LaunchedEffect(Unit){ focus.requestFocus() }
    BackHandler(playing<0 && (page!=0 && profile.isNotBlank() || group!=null)){
        page=0; group=null
    }
    Box(Modifier.fillMaxSize()){
    Row(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xff18383b),Color(0xff11151e),Color(0xff090a10))))){
        Column(Modifier.fillMaxHeight().width(width).background(Color.Black.copy(.32f)).padding(12.dp)
            .onFocusChanged { expanded=it.hasFocus }.focusGroup(),verticalArrangement=Arrangement.spacedBy(16.dp)){
            Text(if(expanded)"L U M A" else "L",color=mint,fontSize=23.sp,modifier=Modifier.padding(10.dp))
            listOf("Live TV","Favourites","Settings").forEachIndexed { i,name->
                Action(if(expanded)name else listOf("▶","★","⚙")[i],
                    (if(i==2) Modifier.focusRequester(focus) else Modifier).fillMaxWidth()){
                    preview=null; page=i; group=null
                }
            }
        }
        Column(Modifier.weight(1f).padding(20.dp,14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(if(page==2)"L U M A    /    SETTINGS" else profile.uppercase()+"    /    "+visible.size+" CHANNELS",color=mint)
            if(page==2)Text("Settings",fontSize=30.sp)
            if(status.isNotEmpty())Text(status,color=mint)
            if(page==2) key(schedule,profile){ Setup(profile,vm,schedule) }
            else if(all.isEmpty()) Action("Connect a provider"){ page=2 }
            else {

                val groups=remember(all){ all.map { it.group }.distinct() }
                LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(6.dp)){
                    item { Action(if(group==null)"✓ All" else "All"){ group=null } }
                    items(groups){ g->Action(if(group==g)"✓ $g" else g){ group=g } }
                }
                key(group,page,schedule){
                    schedule?.let { source->
                        Timeline(visible,source,{id(it) in stars},{vm.toggle(id(it),id(it) in stars)},
                            {preview=it},{x,y->pos=IntOffset(x,y)},playing>=0){playing=it}
                    }
                }
            }
        }
    }
    if(page!=2 && visible.isNotEmpty()){
        val full=playing in visible.indices
        val stream=visible.getOrNull(playing) ?: preview ?: visible.first()
        Cinema(stream,full,Modifier.offset { pos }.size(198.dp,112.dp).padding(2.dp).clip(RoundedCornerShape(8.dp)),
            {playing=(playing+it+visible.size)%visible.size}){preview=stream;playing=-1;focus.requestFocus()}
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
                    Action("Refresh playlist"){vm.connect(profile,refresh=true)}
                    Action("Replace provider"){form="provider"}
                }
            }
            Column(Modifier.fillMaxWidth().background(Color.White.copy(.06f),RoundedCornerShape(16.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("TV guide   ·   "+status,color=mint)
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    listOf(3,7).forEach { n-> Action(if(n==days)"✓ $n days" else "$n days"){if(n!=days)vm.duration(n)} }
                    Action("Refresh guide"){vm.refreshGuide()}
                }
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
