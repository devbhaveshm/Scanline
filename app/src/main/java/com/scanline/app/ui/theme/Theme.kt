package com.scanline.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ScanlineColorScheme = darkColorScheme(
    primary = Scan,
    onPrimary = OnScan,
    secondary = Amber,
    background = Ink,
    onBackground = TextCol,
    surface = Panel,
    onSurface = TextCol,
    surfaceVariant = Panel2,
    onSurfaceVariant = Muted,
    outline = BorderCol,
    error = Danger,
    onError = OnScan
)

@Composable
fun ScanlineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScanlineColorScheme,
        typography = AppTypography,
        content = content
    )
}
