package com.nh.videocompressor.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val LocalIsDark = staticCompositionLocalOf { false }

val Blue = Color(0xFF2563EB)
val BlueDeep = Color(0xFF1D4ED8)
val Cyan = Color(0xFF06B6D4)
val Violet = Color(0xFF7C3AED)
val Orange = Color(0xFFEA580C)
val Ink = Color(0xFF0B1620)
val Success = Color(0xFF16A34A)

val AccentBrush = Brush.linearGradient(listOf(Blue, Cyan))
val HeroBrush = Brush.linearGradient(listOf(Color(0xFF0B0F1A), Color(0xFF0F1E4A), Color(0xFF1D4ED8)))
val DarkScreenBrush = Brush.verticalGradient(listOf(Color(0xFF0B1220), Ink))

private val LightColors = lightColorScheme(
    primary = Ink, onPrimary = Color.White,
    primaryContainer = Color(0xFFE6EEFF), onPrimaryContainer = Blue,
    secondary = Color(0xFF52525B), onSecondary = Color.White,
    background = Color(0xFFF2F5F9), onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFE9EEF5), onSurfaceVariant = Color(0xFF5F6B7E),
    outline = Color(0xFFC9D2DE), outlineVariant = Color(0xFFDCE3EC),
    error = Color(0xFFDC2626)
)

private val DarkColors = darkColorScheme(
    primary = Color.White, onPrimary = Ink,
    primaryContainer = Color(0xFF14264F), onPrimaryContainer = Color(0xFF8DB1FF),
    secondary = Color(0xFFA1A1AA), onSecondary = Ink,
    background = Ink, onBackground = Color.White,
    surface = Color(0xFF131C26), onSurface = Color.White,
    surfaceVariant = Color(0xFF1E2833), onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3F3F46), outlineVariant = Color(0xFF263241),
    error = Color(0xFFF87171)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineSmall = TextStyle(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp, lineHeight = 15.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium)
)

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun VideoCompressorTheme(dark: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
