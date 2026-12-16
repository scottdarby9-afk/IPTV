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
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

private data class Listing(val shows:List<Show>,val status:String)
private class Selection(val channel:Stream,val show:Show?,val status:String)

@Composable fun ColumnScope.Timeline(rows:List<Stream>,schedule:Schedule,saved:(Stream)->Boolean,
    star:(Stream)->Unit,play:(Int)->Unit){
    if(rows.isEmpty()){Text("No channels in this group");return}
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit){ while(true){ delay(30000); now=System.currentTimeMillis() } }
    val from=now-now%HALF
    val span=3*HALF
    val clock=remember { SimpleDateFormat("HH:mm",Locale.getDefault()) }
    fun time(t:Long)=clock.format(Date(t))
    val selection=remember(rows){ mutableStateOf<Selection?>(null) }

    val state=rememberLazyListState()
    var needsFocus by remember(rows){ mutableStateOf(true) }
    LaunchedEffect(rows){ state.scrollToItem(0) }
    Column(Modifier.fillMaxWidth().height(119.dp)){
        val picked=selection.value
        val show=picked?.show
        Row {
            Text(picked?.channel?.name ?: rows.first().name,Modifier.weight(1f),color=mint,maxLines=1)
            Text(time(now),color=mint)
        }
        Text(show?.title ?: picked?.status ?: "Loading guide…",fontSize=26.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        if(show!=null){
            Text(time(show.start)+"  –  "+time(show.end)+"     •     "+(show.end-show.start)/60000+" min",fontSize=13.sp,color=mint)
            Text(show.description,fontSize=14.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
    val label=208.dp
    Row(Modifier.fillMaxWidth()){
        Text("Today",Modifier.width(label),color=mint,fontSize=14.sp)
        repeat(3){ Text(time(from+it*HALF),Modifier.weight(1f),fontSize=14.sp) }
        Spacer(Modifier.width(54.dp))
    }
    Box(Modifier.weight(1f).fillMaxWidth()){
        LazyColumn(state=state,verticalArrangement=Arrangement.spacedBy(4.dp)){
            itemsIndexed(rows){ i,ch->
                val initial=remember { FocusRequester() }
                if(i==0 && needsFocus)LaunchedEffect(rows){ initial.requestFocus(); needsFocus=false }
                var listing by remember(ch,schedule){ mutableStateOf(Listing(emptyList(),"Loading guide…")) }
                LaunchedEffect(ch,schedule,from){
                    delay(140)
                    listing=try {
                        val data=schedule.programmes(ch)
                        Listing(data,if(schedule.available)"No listings" else "Add XMLTV in Providers")
                    } catch(e:CancellationException){throw e}
                    catch(_:Exception){Listing(emptyList(),"Guide unavailable")}
                }
                val current=listing.shows.firstOrNull { now>=it.start && now<it.end }
                val parts=remember(listing,from){window(listing.shows,from,from+span)}
                var focused by remember(ch){mutableIntStateOf(-1)}
                LaunchedEffect(focused,listing,now){
                    if(focused>=0 || i==0 && (selection.value==null || selection.value?.status=="Loading guide…" && selection.value?.channel===ch)){
                        val piece=parts.getOrNull(focused-1)
                        val show=if(focused<=0)current else listing.shows.firstOrNull { piece!=null && piece.start>=it.start && piece.start<it.end }
                        selection.value=Selection(ch,show,listing.status)
                    }
                }
                Row(Modifier.fillMaxWidth().height(42.dp),verticalAlignment=Alignment.CenterVertically){
                    Cell("${i+1}   ${ch.name}",(if(i==0)Modifier.focusRequester(initial) else Modifier).width(label),true,
                        {focused=if(it)0 else -1}){play(i)}
                    Row(Modifier.weight(1f)){
                        parts.forEachIndexed { index,p->
                            Cell(p.title.ifBlank { if(parts.size==1)listing.status else "—" },
                                Modifier.weight((p.end-p.start).toFloat()),false,
                                {focused=if(it)index+1 else -1}){play(i)}
                        }
                    }
                    Cell(if(saved(ch))"★" else "☆",Modifier.width(54.dp),true,{if(it)focused=0}){star(ch)}
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(start=label,end=54.dp)){
            Spacer(Modifier.offset(x=maxWidth*((now-from).toFloat()/span)).width(2.dp).fillMaxHeight().background(mint.copy(.62f)))
        }
    }
}

@Composable private fun Cell(text:String,mod:Modifier,channel:Boolean,focus:(Boolean)->Unit,click:()->Unit){
    var active by remember {mutableStateOf(false)}
    Box(mod.fillMaxHeight().padding(horizontal=1.dp)
        .background(if(active)Color(0xffdaecff) else if(channel)Color(0xaa345484) else Color(0x80305187),RoundedCornerShape(6.dp))
        .onFocusChanged {active=it.isFocused;focus(active)}.clickable(onClick=click)
        .padding(horizontal=9.dp),contentAlignment=Alignment.CenterStart){
        Text(text,color=if(active)Color(0xff0a1c39) else Color.White,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
