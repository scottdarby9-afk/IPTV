package tv.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.*

@Composable fun LumaRail(rail:FocusRequester,grid:FocusRequester,favourites:Boolean,hasRows:Boolean,
    guide:()->Unit,stars:()->Unit,settings:()->Unit){
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.width(if(expanded)192.dp else 60.dp).fillMaxHeight()
        .background(palette.rail).padding(horizontal=8.dp,vertical=16.dp)
        .onFocusChanged {expanded=it.hasFocus}.onPreviewKeyEvent {
            if(it.type==KeyEventType.KeyDown && it.key==Key.DirectionRight && hasRows){
                grid.requestFocus();true
            }else false
        }.focusGroup(),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            val markColor=accent
            Canvas(Modifier.size(44.dp).padding(9.dp)){
                val w=size.width
                drawPath(Path().apply { moveTo(0f,0f);lineTo(.16f*w,0f);lineTo(.16f*w,.84f*w);lineTo(w,.84f*w);lineTo(w,w);lineTo(0f,w);close()
                    moveTo(.33f*w,0f);lineTo(w,.34f*w);lineTo(.33f*w,.68f*w);close() },markColor)
            }
            if(expanded)Text("L U M A",color=accent,fontSize=18.sp)
        }
        Spacer(Modifier.height(12.dp))
        RailItem("Guide",Icons.AutoMirrored.Filled.List,expanded,!favourites,if(!favourites)Modifier.focusRequester(rail) else Modifier,guide)
        RailItem("Favourites",Icons.Default.Star,expanded,favourites,if(favourites)Modifier.focusRequester(rail) else Modifier,stars)
        Spacer(Modifier.weight(1f))
        RailItem("Settings",Icons.Default.Settings,expanded,false,Modifier,settings)
    }
}

@Composable private fun RailItem(label:String,icon:ImageVector,expanded:Boolean,selected:Boolean,mod:Modifier,action:()->Unit){
    var hot by remember {mutableStateOf(false)}
    val tone=if(hot)Color.Black else if(selected)accent else palette.text
    Row(mod.fillMaxWidth().height(44.dp).background(if(hot)accent else if(selected)accent.copy(.1f) else Color.Transparent,RoundedCornerShape(12.dp))
        .onFocusChanged {hot=it.isFocused}.clickable(onClick=action),verticalAlignment=Alignment.CenterVertically){
        Icon(icon,label,Modifier.size(44.dp).padding(10.dp),tint=tone)
        if(expanded)Text(label,color=tone,fontSize=15.sp)
    }
}
