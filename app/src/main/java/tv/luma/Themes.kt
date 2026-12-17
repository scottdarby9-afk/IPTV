package tv.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

enum class LumaTheme(
    val title:String, val accent:Color, val glow:Color, val header:Color,
    val guide:Color, val middle:Color, val base:Color, val rail:Color, val panel:Color,
    val button:Color, val channel:Color, val text:Color, val muted:Color, val shade:Color
){
    TEAL("Dark Teal",Color(0xff80f5cd),Color(0xff163034),Color(0xff0b191e),
        Color(0xff111d22),Color(0xff10171c),Color(0xff080e13),Color(0xff091317),Color(0xff121e22),
        Color(0xff26343e),Color(0x3095dacb),Color(0xffd6dfe1),Color(0xffb5c9ca),Color(0xff04090d)),
    BLUE("Midnight Blue",Color(0xff91ceff),Color(0xff1c3d71),Color(0xff0b1936),
        Color(0xff13294a),Color(0xff101b34),Color(0xff060a19),Color(0xff080f24),Color(0xff101d38),
        Color(0xff223759),Color(0x3897bdff),Color(0xffe5efff),Color(0xffb4c9e7),Color(0xff02081a)),
    PLUM("Royal Plum",Color(0xffd9b6ff),Color(0xff492454),Color(0xff25132f),
        Color(0xff2d1a3a),Color(0xff1c142c),Color(0xff0d0919),Color(0xff160e22),Color(0xff261a34),
        Color(0xff423052),Color(0x35cda0ff),Color(0xfff2eaff),Color(0xffcfc1df),Color(0xff0f0518)),
    GOLD("Champagne",Color(0xffffd997),Color(0xff433622),Color(0xff211d18),
        Color(0xff28231c),Color(0xff191816),Color(0xff090909),Color(0xff11100e),Color(0xff23201c),
        Color(0xff3a342b),Color(0x31f0cb87),Color(0xfffff4df),Color(0xffd8ccba),Color(0xff0d0904)),
    ROSE("Rosewood",Color(0xffffafa5),Color(0xff55232a),Color(0xff2c141a),
        Color(0xff351c22),Color(0xff22151b),Color(0xff110b0f),Color(0xff1b0e13),Color(0xff2d1a20),
        Color(0xff4b2c33),Color(0x36f29490),Color(0xffffe6de),Color(0xffe5bebf),Color(0xff14060a));

    companion object {
        fun restore(value:String?)=entries.firstOrNull { it.name==value } ?: TEAL
    }
}

private val LocalLuma=compositionLocalOf { LumaTheme.TEAL }
val palette:LumaTheme @Composable get()=LocalLuma.current
val accent:Color @Composable get()=palette.accent

@Composable fun LumaStyle(theme:LumaTheme,content:@Composable ()->Unit){
    val scheme=remember(theme){ darkColorScheme(
        primary=theme.accent,onPrimary=theme.base,secondary=theme.accent,
        background=theme.base,surface=theme.panel,onSurface=Color.White,
        onSurfaceVariant=theme.muted,surfaceVariant=theme.button,outline=theme.muted
    ) }
    CompositionLocalProvider(LocalLuma provides theme){
        MaterialTheme(colorScheme=scheme,content=content)
    }
}

@Composable fun ThemePicker(active:LumaTheme,first:FocusRequester,choose:(LumaTheme)->Unit){
    Text("Select a theme for this TV",color=palette.muted,fontSize=14.sp)
    LumaTheme.entries.forEach { theme->
        val applied=theme==active
        var focused by remember { mutableStateOf(false) }
        val shape=RoundedCornerShape(12.dp)
        Row(Modifier.fillMaxWidth().height(67.dp)
            .then(if(applied)Modifier.focusRequester(first) else Modifier)
            .onFocusChanged {focused=it.isFocused}
            .background(Brush.horizontalGradient(listOf(theme.glow,theme.header,theme.base)),shape)
            .border(if(focused)2.dp else 1.dp,if(focused)theme.accent else Color.White.copy(.12f),shape)
            .semantics { selected=applied }
            .clickable {choose(theme)}.padding(horizontal=16.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(Modifier.width(60.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                repeat(3){ index->
                    Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
                        Spacer(Modifier.size(20.dp,8.dp).background(if(index==1)theme.accent else theme.channel,RoundedCornerShape(2.dp)))
                        Spacer(Modifier.size(if(index==0)28.dp else 36.dp,8.dp).background(theme.text.copy(.23f),RoundedCornerShape(2.dp)))
                    }
                }
            }
            Column(Modifier.weight(1f)){
                Text(theme.title,color=Color.White,fontSize=17.sp)
                if(theme==LumaTheme.TEAL)Text("Default",color=theme.muted,fontSize=12.sp,lineHeight=15.sp)
            }
            if(applied)Icon(Icons.Default.Check,"Selected",tint=theme.accent)
            else Spacer(Modifier.size(15.dp).background(theme.accent,androidx.compose.foundation.shape.CircleShape))
        }
    }
}
