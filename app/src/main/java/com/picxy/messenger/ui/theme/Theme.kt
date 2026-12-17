package com.picxy.messenger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PicxyColors {
    val PureBlack = Color(0xFF080808)
    val SurfaceDark = Color(0xFF151515)
    val SurfaceElevated = Color(0xFF1B1B1B)
    val SurfacePressed = Color(0xFF202020)
    val Hairline = Color(0xFF202020)
    val SubtleBorder = Color(0xFF202020)
    val PureWhite = Color(0xFFF4F4F0)
    val OffWhite = Color(0xFFEDEDE8)
    val SoftWhite = Color(0xFFE3E3DC)
    val TextSecondary = Color(0xFF8C8C8C)
    val TextMuted = Color(0xFF555555)
}

private val PicxyColorScheme = darkColorScheme(
    primary = PicxyColors.PureWhite,
    onPrimary = PicxyColors.PureBlack,
    secondary = PicxyColors.OffWhite,
    onSecondary = PicxyColors.PureBlack,
    background = PicxyColors.PureBlack,
    onBackground = PicxyColors.PureWhite,
    surface = PicxyColors.SurfaceDark,
    onSurface = PicxyColors.PureWhite,
    surfaceVariant = PicxyColors.SurfaceElevated,
    onSurfaceVariant = PicxyColors.TextSecondary,
    outline = PicxyColors.Hairline,
    outlineVariant = PicxyColors.SubtleBorder
)

@Composable
fun PicxyMessengerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PicxyColorScheme,
        typography = PicxyTypography,
        content = content
    )
}
