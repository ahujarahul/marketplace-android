// Path: core/design-system/src/main/kotlin/com/rogers/designsystem/Theme.kt
package com.rogers.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = RogersRed,
    onPrimary = NeutralWhite,
    primaryContainer = RogersRedLight,
    onPrimaryContainer = NeutralWhite,
    secondary = NeutralGray600,
    onSecondary = NeutralWhite,
    background = BackgroundLight,
    onBackground = NeutralGray800,
    surface = SurfaceLight,
    onSurface = NeutralGray800,
    surfaceVariant = NeutralGray100,
    onSurfaceVariant = NeutralGray600,
    outline = NeutralGray200,
    error = ErrorRed,
    onError = NeutralWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = RogersRedLight,
    onPrimary = NeutralBlack,
    primaryContainer = RogersRedDark,
    onPrimaryContainer = NeutralWhite,
    secondary = NeutralGray400,
    onSecondary = NeutralBlack,
    background = BackgroundDark,
    onBackground = NeutralOffWhite,
    surface = SurfaceDark,
    onSurface = NeutralOffWhite,
    surfaceVariant = NeutralGray800,
    onSurfaceVariant = NeutralGray400,
    outline = NeutralGray600,
    error = RogersRedLight,
    onError = NeutralBlack
)

@Composable
fun MarketplaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = MarketplaceTypography,
        content = content
    )
}
