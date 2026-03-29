package com.waqeup.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val AppColorScheme = lightColorScheme(
    primary        = md_primary,
    onPrimary      = md_on_primary,
    surface        = md_surface,
    background     = md_background,
    onSurface      = md_on_surface,
    onBackground   = md_on_surface,
    outline        = md_outline,
)

@Composable
fun WaqeupTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography  = AppTypography,
        content     = content,
    )
}
