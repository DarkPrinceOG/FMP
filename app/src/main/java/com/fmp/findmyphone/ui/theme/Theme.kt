package com.fmp.findmyphone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = AmoledBlack,
    primaryContainer = SurfaceVariant,
    onPrimaryContainer = PureWhite,
    secondary = MutedGray,
    onSecondary = PureWhite,
    background = AmoledBlack,
    onBackground = PureWhite,
    surface = OffBlack,
    onSurface = PureWhite,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = MutedGray,
    outline = HairlineBorder
)

@Composable
fun FindMyPhoneTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
