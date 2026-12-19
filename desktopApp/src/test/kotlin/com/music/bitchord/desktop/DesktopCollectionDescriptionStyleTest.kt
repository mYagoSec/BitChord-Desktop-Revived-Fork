package com.music.bitchord.desktop

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopCollectionDescriptionStyleTest {
    @Test
    fun releaseDescriptionUsesLargerConsistentMediumTypography() {
        val base = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )

        val result = desktopReleaseDescriptionStyle(base)

        assertEquals(15.sp, result.fontSize)
        assertEquals(22.sp, result.lineHeight)
        assertEquals(FontWeight.Medium, result.fontWeight)
        assertEquals(FontFamily.SansSerif, result.fontFamily)
    }
}
