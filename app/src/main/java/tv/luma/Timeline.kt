package tv.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.*
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

private data class Listing(val shows:List<Show>,val status:String)
private class Selection(val channel:Stream,val show:Show?,val status:String)

@Composable fun ColumnScope.Timeline(rows:List<Stream>,schedule:Schedule,saved:(Stream)->Boolean,
    star:(Stream)->Unit,preview:(Stream)->Unit,position:(Int,Int)->Unit,full:Boolean,play:(Int)->Unit){
    if(rows.isEmpty()){Text("No channels in this group");return}
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit){ while(true){ delay(30000); now=System.currentTimeMillis() } }
    val base=now-now%HALF
    val span=3*HALF
    val limit=horizon(base,schedule.days)-span
    var offset by remember { mutableLongStateOf(0) }
    val from=if(offset==0L)base else offset.coerceIn(base,limit)
    val clock=remember { SimpleDateFormat("HH:mm",Locale.getDefault()) }
    val date=remember { SimpleDateFormat("EEE d MMM",Locale.getDefault()) }
    fun time(t:Long)=clock.format(Date(t))
    val selection=remember(rows){ mutableStateOf<Selection?>(null) }
    val state=rememberLazyListState()
    var needsFocus by remember(rows){ mutableStateOf(true) }
    val revision by schedule.revision.collectAsState()
    LaunchedEffect(rows){ state.scrollToItem(0) }
    Row(Modifier.fillMaxWidth().height(112.dp),horizontalArrangement=Arrangement.spacedBy(18.dp)){
        Column(Modifier.weight(1f)){
            val picked=selection.value
            val show=picked?.show
            Text(picked?.channel?.name ?: rows.first().name,color=mint,maxLines=1,fontSize=14.sp)
            Text(show?.title ?: picked?.status ?: "Loading guide…",fontSize=23.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(show!=null){
                Text(date.format(Date(show.start))+"    "+time(show.start)+" – "+time(show.end)+"     •     "+(show.end-show.start)/60000+" min",fontSize=13.sp,color=mint)
                Text(show.description,fontSize=14.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.size(198.dp,112.dp).onGloballyPositioned {
            val p=it.positionInRoot()
            position(p.x.toInt(),p.y.toInt())
        }.border(1.dp,mint.copy(.48f),RoundedCornerShape(9.dp)))
    }
    val label=190.dp
    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
        item { Cell("Now  "+time(now),Modifier.width(116.dp).height(32.dp),from==base,{}){offset=0} }
        items(schedule.days){ day->
            val target=horizon(base,day).coerceAtMost(limit)
            Cell(if(day==0)"Today" else date.format(Date(target)),Modifier.width(110.dp).height(32.dp),
                dayKey(from)==dayKey(target),{}){offset=target}
        }
        item { Cell("− 90 min",Modifier.width(100.dp).height(32.dp),false,{}){offset=maxOf(base,from-span)} }
        item { Cell("+ 90 min",Modifier.width(100.dp).height(32.dp),false,{}){offset=minOf(limit,from+span)} }
        item { Cell("End",Modifier.width(64.dp).height(32.dp),from==limit,{}){offset=limit} }
    }
    Row(Modifier.fillMaxWidth()){
        Text(date.format(Date(from)),Modifier.width(label),color=mint,fontSize=14.sp)
        repeat(3){ Text(time(from+it*HALF),Modifier.weight(1f),fontSize=14.sp) }
        Spacer(Modifier.width(52.dp))
    }
    Box(Modifier.weight(1f).fillMaxWidth()){
        LazyColumn(state=state,verticalArrangement=Arrangement.spacedBy(3.dp)){
            itemsIndexed(rows){ i,ch->
                val initial=remember { FocusRequester() }
                val favourite=remember { FocusRequester() }
                if(i==0 && needsFocus && !full)LaunchedEffect(rows){ initial.requestFocus(); needsFocus=false }
                var listing by remember(ch,schedule){ mutableStateOf(Listing(emptyList(),"Loading guide…")) }
                LaunchedEffect(ch,schedule,revision){
                    delay(100)
                    val cached=schedule.saved(ch)
                    if(cached.isNotEmpty())listing=Listing(cached,"No listings")
                    try {
                        val data=schedule.programmes(ch)
                        listing=Listing(data,if(schedule.available)"No listings" else "Add XMLTV in Settings")
                    } catch(e:CancellationException){throw e}
                    catch(_:Exception){ if(cached.isEmpty())listing=Listing(emptyList(),"Guide unavailable") }
                }
                val parts=remember(listing,from){window(listing.shows,from,from+span)}
                var focused by remember(ch){mutableIntStateOf(-1)}
                LaunchedEffect(focused,listing,now,from,full){
                    if(!full && (focused>=0 || i==0 && selection.value==null)){
                        val moment=parts.getOrNull(focused-1)?.start ?: maxOf(now,from)
                        val show=listing.shows.firstOrNull { moment>=it.start && moment<it.end }
                        selection.value=Selection(ch,show,listing.status)
                        preview(ch)
                    }
                }
                Row(Modifier.fillMaxWidth().height(39.dp),verticalAlignment=Alignment.CenterVertically){
                    Cell("${i+1}   ${ch.name}",Modifier.focusRequester(initial).width(label),true,
                        {focused=if(it)0 else -1}){play(i)}
                    Row(Modifier.weight(1f)){
                        parts.forEachIndexed { index,p->
                            val width=(p.end-p.start).toFloat()
                            Cell(p.title.ifBlank { if(parts.size==1)listing.status else "—" },
                                Modifier.weight(width).onPreviewKeyEvent { e->
                                    if(e.type!=KeyEventType.KeyDown)false
                                    else if(e.key==Key.DirectionRight && index==parts.lastIndex && from<limit && e.nativeKeyEvent.repeatCount>0){
                                        offset=minOf(limit,from+span)
                                        initial.requestFocus()
                                        true
                                    } else if(e.key==Key.DirectionLeft && index==0 && from>base && e.nativeKeyEvent.repeatCount>0){
                                        offset=maxOf(base,from-span)
                                        initial.requestFocus()
                                        true
                                    } else false
                                },false,{focused=if(it)index+1 else -1}){play(i)}
                        }
                    }
                    Cell(if(saved(ch))"★" else "☆",Modifier.focusRequester(favourite).onPreviewKeyEvent { e->
                        if(e.type==KeyEventType.KeyDown && e.key==Key.DirectionRight && from<limit){
                            offset=minOf(limit,from+span); initial.requestFocus();true
                        } else false
                    }.width(52.dp),true,{if(it)focused=0}){star(ch)}
                }
            }
        }
        if(now in from until from+span)BoxWithConstraints(Modifier.fillMaxSize().padding(start=label,end=52.dp)){
            Spacer(Modifier.offset(x=maxWidth*((now-from).toFloat()/span)).width(2.dp).fillMaxHeight().background(mint.copy(.58f)))
        }
    }
}

@Composable private fun Cell(text:String,mod:Modifier,channel:Boolean,focus:(Boolean)->Unit,click:()->Unit){
    var active by remember {mutableStateOf(false)}
    val shape=RoundedCornerShape(7.dp)
    Box(mod.fillMaxHeight().padding(horizontal=1.dp)
        .background(if(active)mint else if(channel)Color(0x3095dacb) else Color(0x16ffffff),shape)
        .border(1.dp,Color.White.copy(.10f),shape)
        .onFocusChanged {active=it.isFocused;focus(active)}.clickable(onClick=click)
        .padding(horizontal=9.dp),contentAlignment=Alignment.CenterStart){
        Text(text,color=if(active)Color(0xff092622) else Color.White,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
