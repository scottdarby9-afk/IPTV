package tv.luma

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.flow.MutableStateFlow

private enum class Page(val title:String){
    ROOT("Settings"),SOURCE("Provider"),CHANNELS("Live TV"),GUIDE("TV guide"),
    VIDEO("Playback"),STYLE("Appearance"),THEME("Theme"),DIAG("Diagnostics"),ABOUT("About"),
    GROUPS("Categories"),HIDDEN("Hidden channels"),LOGIN("Connect provider"),XML("Guide source")
}

@Composable private fun Option(label:String,details:String="",icon:ImageVector?=null,
    enabledValue:Boolean?=null,arrow:Boolean=false,mod:Modifier=Modifier,click:()->Unit){
    var hot by remember {mutableStateOf(false)}
    val fg=if(hot)palette.base else Color.White
    Row(mod.fillMaxWidth().background(if(hot)accent else Color.Transparent,RoundedCornerShape(11.dp))
        .onFocusChanged {hot=it.isFocused}.clickable(onClick=click)
        .padding(14.dp,10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        if(icon!=null)Icon(icon,null,tint=fg,modifier=Modifier.size(23.dp))
        Column(Modifier.weight(1f)){
            Text(label,fontSize=16.sp,color=fg,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(details.isNotEmpty())Text(details,fontSize=12.sp,lineHeight=16.sp,color=fg.copy(.76f),maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        if(enabledValue!=null)Switch(checked=enabledValue,onCheckedChange=null,colors=SwitchDefaults.colors(
            checkedTrackColor=if(hot)palette.glow else accent,checkedThumbColor=if(hot)accent else Color.Black))
        else if(arrow)Text("›",fontSize=23.sp,color=fg)
    }
}

@Composable fun TvSettings(vm:Guide,stats:MutableStateFlow<PlaybackStats>,profile:String,source:Schedule?,groups:List<String>,group:String?,
    hidden:List<Stream>,restore:(Stream)->Unit,choose:(String?)->Unit,close:()->Unit){
    var page by remember { mutableStateOf(if(profile.isEmpty())Page.LOGIN else Page.ROOT) }
    var returnTo by remember {mutableStateOf(Page.SOURCE)}
    val theme by vm.theme.collectAsState()
    val prefs by vm.options.collectAsState()
    val days by vm.days.collectAsState()
    val message by vm.message.collectAsState()
    val empty=remember {MutableStateFlow("")}
    val update by (source?.status ?: empty).collectAsState()
    fun back(){
        page=when(page){
            Page.ROOT->{close();return}
            Page.GROUPS,Page.HIDDEN->Page.CHANNELS
            Page.LOGIN->if(profile.isBlank()){close();return}else Page.SOURCE
            Page.THEME->Page.STYLE
            Page.XML->Page.GUIDE
            else->Page.ROOT
        }
    }
    Dialog(onDismissRequest={back()},properties=DialogProperties(usePlatformDefaultWidth=false)){
        val slide=remember {Animatable(1f)}
        LaunchedEffect(Unit){slide.animateTo(0f,tween(170))}
        Box(Modifier.fillMaxSize().background(Color.Black.copy(.48f))){
            Column(Modifier.align(Alignment.CenterEnd).width(440.dp).fillMaxHeight()
                .graphicsLayer {translationX=size.width*slide.value}
                .background(palette.panel).padding(22.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                key(page){
                    val first=remember {FocusRequester()}
                    val target=Modifier.focusRequester(first)
                    LaunchedEffect(Unit){first.requestFocus()}
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(page.title,fontSize=25.sp,modifier=Modifier.weight(1f))
                        Action(if(page==Page.ROOT)"Close" else "Back",
                            if(page in listOf(Page.DIAG,Page.ABOUT,Page.LOGIN,Page.XML,Page.HIDDEN,Page.GROUPS))target else Modifier){back()}
                    }
                    if(message.isNotEmpty())Text(message,color=accent,fontSize=13.sp)
                    when(page){
                        Page.LOGIN,Page.XML->ConnectionForm(profile,vm,source,if(page==Page.LOGIN)"provider" else "xml"){back()}
                        Page.GROUPS->LazyColumn{
                            item { Option("All channels",if(group==null)"Selected" else ""){choose(null)} }
                            items(groups){g->Option(g,if(group==g)"Selected" else ""){choose(g)}}
                        }
                        Page.HIDDEN->{
                            if(hidden.isEmpty())Text("All channels are visible. Hold Select on a channel to hide it.")
                            LazyColumn {items(hidden){ch->Option(ch.name,"Show channel"){restore(ch)}}}
                        }
                        else->Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            when(page){
                                Page.ROOT->{
                                    @Composable fun section(p:Page,detail:String,icon:ImageVector){
                                        Option(p.title,detail,icon,arrow=true,mod=if(returnTo==p)target else Modifier){
                                            returnTo=p;page=p
                                        }
                                    }
                                    section(Page.SOURCE,profile,Icons.Default.Person)
                                    section(Page.CHANNELS,"Categories and hidden channels",Icons.Default.Star)
                                    section(Page.GUIDE,"$days days  ·  Listings and refresh",Icons.Default.DateRange)
                                    section(Page.VIDEO,"Guide audio, picture and subtitles",Icons.Default.PlayArrow)
                                    section(Page.STYLE,theme.title+"  ·  Theme and layout",Icons.Default.Settings)
                                    section(Page.DIAG,"Frame rate, buffer and dropped frames",Icons.Default.Build)
                                    section(Page.ABOUT,"Version and remote controls",Icons.Default.Info)
                                }
                                Page.SOURCE->{
                                    Text(profile+"   ·   "+if(source?.m3u==true)"M3U" else "Xtream Codes",color=accent)
                                    Option("Refresh playlist","Keep your current provider",Icons.Default.Refresh,mod=target){vm.connect(profile,refresh=true)}
                                    Option("Replace provider","Connect a different playlist or account",arrow=true){page=Page.LOGIN}
                                }
                                Page.CHANNELS->{
                                    Option("Categories",group?:"All channels",arrow=true,mod=target){page=Page.GROUPS}
                                    Option("Hidden channels","${hidden.size} hidden",arrow=true){page=Page.HIDDEN}
                                }
                                Page.GUIDE->{
                                    Text("Listing range",color=accent)
                                    listOf(3,7).forEach { n->
                                        Option("$n days",icon=if(days==n)Icons.Default.Check else null,mod=if(n==3)target else Modifier){
                                            if(days!=n)vm.duration(n)
                                        }
                                    }
                                    Option("Refresh guide",update,Icons.Default.Refresh){vm.refreshGuide()}
                                    if(source?.m3u==true)Option("Secondary XMLTV",if(source.attached)"Connected" else "Add a guide source",arrow=true){page=Page.XML}
                                }
                                Page.VIDEO->{
                                    Option("Keep audio in guide","Continue listening after leaving full screen",enabledValue=prefs.guideAudio,mod=target){
                                        vm.configure(prefs.copy(guideAudio=!prefs.guideAudio))
                                    }
                                    Option("Zoom to fill","Crop the edges to fill the TV screen",enabledValue=prefs.zoom){vm.configure(prefs.copy(zoom=!prefs.zoom))}
                                    Option("Subtitles","Show available default subtitles",enabledValue=prefs.captions){vm.configure(prefs.copy(captions=!prefs.captions))}
                                }
                                Page.THEME->ThemePicker(theme,first,vm::selectTheme)
                                Page.STYLE->{
                                    Option("Theme",theme.title,arrow=true,mod=target){page=Page.THEME}
                                    Option("Channel logos",enabledValue=prefs.logos){vm.configure(prefs.copy(logos=!prefs.logos))}
                                    Option("Current time line",enabledValue=prefs.marker){vm.configure(prefs.copy(marker=!prefs.marker))}
                                    Option("Compact rows","Fit more channels on screen",enabledValue=prefs.compact){vm.configure(prefs.copy(compact=!prefs.compact))}
                                    Option("24-hour clock",enabledValue=prefs.clock24){vm.configure(prefs.copy(clock24=!prefs.clock24))}
                                }
                                Page.DIAG->Diagnostics(stats)
                                Page.ABOUT->{
                                    Text("Luma TV   ·   0.7.0",color=accent)
                                    Text("Hold Select on a channel, then release to manage favourites or hide it. Use Left and Right to browse by half hour. Press Left at live time to open the sidebar.")
                                }
                                else->Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
