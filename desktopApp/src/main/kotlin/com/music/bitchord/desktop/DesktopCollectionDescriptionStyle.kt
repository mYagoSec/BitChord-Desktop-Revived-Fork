package com.music.bitchord.desktop

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Shared editorial typography for provider-supplied album and playlist descriptions.
 * The caller supplies the active theme's body style so the configured font family is preserved.
 */
internal fun desktopReleaseDescriptionStyle(base: TextStyle): TextStyle = base.copy(
    fontSize = 15.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Medium,
)
