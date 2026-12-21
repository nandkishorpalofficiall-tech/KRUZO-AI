package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.KruzoPalette

val KruzoShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KruzoTheme(
    palette: KruzoPalette = KruzoPalette.CRIMSON,
    fontStyle: AppFontStyle = AppFontStyle.INSTAGRAM,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.cardTint,
            onPrimaryContainer = TextPrimary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            background = BgAmoled,
            onBackground = TextPrimary,
            surface = CardDark,
            onSurface = TextPrimary,
            surfaceVariant = BgElevated,
            onSurfaceVariant = TextMuted,
            outline = CardBorder
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3E52C4),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE7ECFF),
            onPrimaryContainer = Color(0xFF131D4E),
            secondary = Color(0xFF129AC2),
            onSecondary = Color.White,
            background = Color(0xFFF6F7FC),
            onBackground = Color(0xFF171B2E),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF171B2E),
            surfaceVariant = Color(0xFFEAEEF9),
            onSurfaceVariant = Color(0xFF545D7A),
            outline = Color(0xFFD2D8EA)
        )
    }
    val typography = remember(fontStyle) { buildKruzoTypography(fontStyle) }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = KruzoShapes,
        content = content
    )
}
