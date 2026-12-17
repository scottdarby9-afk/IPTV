package tv.luma

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class ThemeTest {
    @Test fun defaultsAndRestore(){
        assertEquals(LumaTheme.TEAL,LumaTheme.restore(null))
        assertEquals(LumaTheme.TEAL,LumaTheme.restore("removed"))
        assertEquals(5,LumaTheme.entries.map { it.title }.distinct().size)
        LumaTheme.entries.forEach {assertEquals(it,LumaTheme.restore(it.name))}
    }
    @Test fun readableTextAndFocus(){
        fun check(fg:Color,bg:Color){
            val ratio=(fg.luminance()+.05f)/(bg.luminance()+.05f)
            assertTrue("Contrast $ratio",ratio>=4.5f)
        }
        for(theme in LumaTheme.entries){
            check(theme.accent,theme.base)
            check(theme.accent,theme.header)
            check(theme.muted,theme.panel)
            check(Color.White,theme.channel.compositeOver(theme.guide))
            check(Color.White,theme.button)
        }
    }
}
