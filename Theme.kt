// app/src/main/java/com/habitflow/app/ui/theme/Theme.kt
package com.habitflow.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ── Brand colours ─────────────────────────────────────────────────────────────
val Teal400   = Color(0xFF4CAEA6)
val Teal700   = Color(0xFF2E7D7A)
val Green400  = Color(0xFF2DB87A)
val Orange400 = Color(0xFFE06B4C)

private val LightScheme = lightColorScheme(
    primary             = Teal400,
    onPrimary           = Color.White,
    primaryContainer    = Color(0xFFD0F0EE),
    onPrimaryContainer  = Teal700,
    secondary           = Green400,
    onSecondary         = Color.White,
    secondaryContainer  = Color(0xFFCCF5E4),
    onSecondaryContainer = Color(0xFF00402A),
    tertiary            = Orange400,
    onTertiary          = Color.White,
    tertiaryContainer   = Color(0xFFFFDDD5),
    background          = Color(0xFFF6F8FA),
    onBackground        = Color(0xFF1A1C1E),
    surface             = Color.White,
    onSurface           = Color(0xFF1A1C1E),
    surfaceVariant      = Color(0xFFF0F4F8),
    outline             = Color(0xFFCDD5DF),
    error               = Color(0xFFE05C5C),
)

private val DarkScheme = darkColorScheme(
    primary             = Color(0xFF80CBC4),
    onPrimary           = Color(0xFF00363A),
    primaryContainer    = Teal700,
    onPrimaryContainer  = Color(0xFFA7F3EF),
    secondary           = Color(0xFF80DEAB),
    onSecondary         = Color(0xFF00391F),
    secondaryContainer  = Color(0xFF005237),
    background          = Color(0xFF121416),
    onBackground        = Color(0xFFE2E3E5),
    surface             = Color(0xFF1C1F21),
    onSurface           = Color(0xFFE2E3E5),
    surfaceVariant      = Color(0xFF2A2D2F),
    outline             = Color(0xFF444749),
    error               = Color(0xFFFF8C8C),
)

@Composable
fun HabitFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkScheme
        else      -> LightScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = AppTypography,
        content     = content,
    )
}


// ─────────────────────────────────────────────────────────────────────────────
// app/src/main/java/com/habitflow/app/ui/theme/Type.kt
// ─────────────────────────────────────────────────────────────────────────────
package com.habitflow.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Using system default (Roboto) — replace Font() entries with custom ttf in
// res/font/ if you want a custom typeface such as Nunito or Poppins.
val AppTypography = Typography(
    displayLarge  = TextStyle(fontSize = 57.sp, lineHeight = 64.sp, fontWeight = FontWeight.Normal),
    displayMedium = TextStyle(fontSize = 45.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal),
    displaySmall  = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Normal),
    headlineLarge  = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall  = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge  = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp),
    titleSmall  = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    bodyLarge   = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.5.sp),
    bodyMedium  = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.25.sp),
    bodySmall   = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.4.sp),
    labelLarge  = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
    labelSmall  = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
)
