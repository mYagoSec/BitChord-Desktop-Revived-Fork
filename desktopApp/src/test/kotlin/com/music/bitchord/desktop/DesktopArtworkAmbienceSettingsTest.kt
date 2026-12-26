package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopArtworkAmbienceSettingsTest {
    @Test
    fun enabledReleaseCoverDepthUsesSubtleDarkThemeShadow() {
        val style = desktopReleaseCoverDepthStyle(enabled = true, isDark = true)

        assertTrue(style.enabled)
        assertEquals(10f, style.elevationDp)
        assertEquals(0.18f, style.ambientAlpha)
        assertEquals(0.26f, style.spotAlpha)
    }

    @Test
    fun enabledReleaseCoverDepthUsesSofterLightThemeShadow() {
        val style = desktopReleaseCoverDepthStyle(enabled = true, isDark = false)

        assertTrue(style.enabled)
        assertEquals(10f, style.elevationDp)
        assertEquals(0.10f, style.ambientAlpha)
        assertEquals(0.16f, style.spotAlpha)
    }

    @Test
    fun disabledReleaseCoverDepthRemovesItsShadowCompletely() {
        val style = desktopReleaseCoverDepthStyle(enabled = false, isDark = true)

        assertFalse(style.enabled)
        assertEquals(0f, style.elevationDp)
        assertEquals(0f, style.ambientAlpha)
        assertEquals(0f, style.spotAlpha)
    }
}
