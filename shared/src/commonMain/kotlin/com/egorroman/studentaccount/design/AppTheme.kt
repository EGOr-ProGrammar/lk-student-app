package com.egorroman.studentaccount.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import studentaccount.shared.generated.resources.Res
import studentaccount.shared.generated.resources.inter_medium
import studentaccount.shared.generated.resources.inter_regular
import studentaccount.shared.generated.resources.inter_semibold

val Orange = Color(0xFFE65416)
private val Beige = Color(0xFFD8D6C9)
private val Grey = Color(0xFF52555A)
private val OffWhite = Color(0xFFF5F5F5)
private val Charcoal = Color(0xFF303236)

object Tokens {
    val small = 8.dp
    val gap = 12.dp
    val screen = 16.dp
    val section = 24.dp
    val wideScreen = 32.dp
    val touch = 48.dp
    val fieldRadius = 12.dp
    val cardRadius = 16.dp
    val featuredCardRadius = 24.dp
}

private val light = lightColorScheme(
    primary = Charcoal, onPrimary = OffWhite,
    primaryContainer = Beige, onPrimaryContainer = Charcoal,
    secondary = Grey, onSecondary = OffWhite,
    secondaryContainer = Beige, onSecondaryContainer = Charcoal,
    background = OffWhite, onBackground = Charcoal,
    surface = OffWhite, onSurface = Charcoal,
    surfaceVariant = Beige, onSurfaceVariant = Grey,
    surfaceContainer = OffWhite, outline = Grey,
)
private val dark = darkColorScheme(
    primary = OffWhite, onPrimary = Charcoal,
    primaryContainer = Charcoal, onPrimaryContainer = OffWhite,
    secondary = Beige, onSecondary = Charcoal,
    secondaryContainer = Charcoal, onSecondaryContainer = OffWhite,
    background = Charcoal, onBackground = OffWhite,
    surface = Grey, onSurface = OffWhite,
    surfaceVariant = Charcoal, onSurfaceVariant = Beige,
    surfaceContainer = Grey, outline = Beige,
)

@Composable
fun StudentTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
        TextStyle(fontFamily = inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

    MaterialTheme(
        colorScheme = if (darkTheme) dark else light,
        typography = Typography(
            headlineLarge = style(32, 40, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum"),
            headlineMedium = style(28, 36, FontWeight.SemiBold),
            titleLarge = style(20, 28, FontWeight.SemiBold),
            titleMedium = style(16, 24, FontWeight.SemiBold),
            bodyLarge = style(16, 24),
            bodyMedium = style(14, 20),
            labelLarge = style(14, 20, FontWeight.Medium),
            labelMedium = style(12, 16, FontWeight.Medium),
        ),
        content = content,
    )
}
