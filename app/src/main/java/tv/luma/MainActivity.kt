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
    val names by vm.names.collectAsState(emptyList())
    val stars by vm.stars.collectAsState(emptySet())
    val all by vm.channels.collectAsState()
    val profile by vm.current.collectAsState()
    val status by vm.message.collectAsState()
    var page by remember { mutableIntStateOf(2) }
    var group by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var playing by remember { mutableIntStateOf(-1) }
    var expanded by remember { mutableStateOf(false) }
    val width=if(expanded) 178.dp else 88.dp
    val focus=remember { FocusRequester() }
    fun id(s:Stream)=listOf(profile,s.group,s.name).joinToString("\u0000")
    val visible=remember(all,group,query,page,stars,profile){
        all.filter { (group==null || it.group==group) && it.name.contains(query,true) && (page!=1 || id(it) in stars) }
    }
    LaunchedEffect(profile){ if(profile.isNotBlank()){ page=0; group=null; query="" } }
    LaunchedEffect(playing){ if(playing<0)focus.requestFocus() }
    BackHandler(playing<0 && (page!=0 && profile.isNotBlank() || group!=null || query!="")){
        page=0; group=null; query=""
    }
    Row(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xff18383b),Color(0xff11151e),Color(0xff090a10))))){
        Column(Modifier.fillMaxHeight().width(width).background(Color.Black.copy(.32f)).padding(12.dp)
            .onFocusChanged { expanded=it.hasFocus }.focusGroup(),verticalArrangement=Arrangement.spacedBy(16.dp)){
            Text(if(expanded)"L U M A" else "L",color=mint,fontSize=23.sp,modifier=Modifier.padding(10.dp))
            listOf("Live TV","Favourites","Providers").forEachIndexed { i,name->
                Action(if(expanded)name else listOf("▶","★","+")[i],
                    (if(i==2) Modifier.focusRequester(focus) else Modifier).fillMaxWidth()){
                    page=i; group=null; query=""
                }
            }
        }
        Column(Modifier.weight(1f).padding(32.dp,20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(if(page==2)"L U M A    /    SOURCES" else profile.uppercase()+"    /    "+visible.size+" CHANNELS",color=mint)
            Text(listOf("Live television","Favourites","Your providers")[page],fontSize=32.sp)
            if(status.isNotEmpty())Text(status,color=mint)
            if(page==2) Setup(names,vm){ if(profile.isNotEmpty())page=0 }
            else if(all.isEmpty()) Action("Connect a provider"){ page=2 }
            else {
                OutlinedTextField(query,{query=it},placeholder={Text("Search channels")},singleLine=true)
                val groups=remember(all){ all.map { it.group }.distinct() }
                LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(6.dp)){
                    item { Action(if(group==null)"✓ All" else "All"){ group=null } }
                    items(groups){ g->Action(if(group==g)"✓ $g" else g){ group=g } }
                }
                if(visible.isEmpty())Text("No matching channels")
                key(group,page,query){
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(8.dp)){
                        itemsIndexed(visible){ i,s->
                            val saved=id(s) in stars
                            Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){
                                Action("${i+1}      ${s.name}",Modifier.weight(1f)){playing=i}
                                Action(if(saved)"★ Saved" else "☆ Save",Modifier.width(126.dp)){vm.toggle(id(s),saved)}
                            }
                        }
                    }
                }
            }
        }
    }
    if(playing in visible.indices) Cinema(visible[playing],{playing=(playing+it+visible.size)%visible.size}){playing=-1}
}

@Composable fun Setup(names:List<String>,vm:Guide,select:()->Unit){
    var xtream by remember { mutableStateOf(true) }
    val fields=remember { mutableStateListOf("","","","") }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        names.forEach { name->
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Action(name){ vm.connect(name); select() }
                Action("Refresh"){ vm.connect(name,refresh=true) }
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Action(if(xtream)"✓ Xtream Codes" else "Xtream Codes"){xtream=true}
            Action(if(!xtream)"✓ M3U" else "M3U"){xtream=false}
            Action("Try demo"){vm.connect("Demo",JSONObject().put("server","demo"))}
        }
        val count=if(xtream)4 else 2
        repeat(count){ i->
            OutlinedTextField(fields[i],{fields[i]=it},Modifier.fillMaxWidth(),singleLine=true,
                label={Text(listOf("Profile name",if(xtream)"Server URL" else "Playlist URL","Username","Password")[i])},
                keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=if(i>0) KeyboardType.Password else KeyboardType.Text),
                visualTransformation=if(i==3 || i==1 && !xtream) PasswordVisualTransformation() else VisualTransformation.None)
        }
        if(fields[1].startsWith("http:"))Text("HTTP sends credentials unencrypted. Prefer HTTPS.")
        if(fields.take(count).all { it.isNotBlank() } && fields[0].trim() !in names && fields[0].trim()!="Demo" && fields[1].trim().matches(Regex("https?://.+"))){
            Action("Connect and save"){
                vm.connect(fields[0].trim(),JSONObject().put("server",fields[1].trim())
                    .put("user",if(xtream)fields[2] else "").put("pass",if(xtream)fields[3] else ""))
            }
        } else Text("Enter a unique profile name and a full http:// or https:// address. Demo is reserved.")
    }
}
