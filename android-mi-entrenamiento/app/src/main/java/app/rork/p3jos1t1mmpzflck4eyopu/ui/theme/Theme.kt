package app.rork.p3jos1t1mmpzflck4eyopu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val Canvas = Color(0xFF0E1519)
    val Surface = Color(0xFF18242B)
    val Surface2 = Color(0xFF22323B)
    val Line = Color(0xFF2C3D46)
    val Text = Color(0xFFE8F1F4)
    val Muted = Color(0xFF9DB4C0)
    val Faint = Color(0xFF6C8592)
    val Accent = Color(0xFF5EE0D0)
    val OnAccent = Color(0xFF07211E)
    val Amber = Color(0xFFFFB547)
    val Danger = Color(0xFFFF7A7A)
}

private val scheme = darkColorScheme(
    primary = C.Accent,
    onPrimary = C.OnAccent,
    primaryContainer = Color(0xFF1C4A46),
    onPrimaryContainer = C.Accent,
    secondary = C.Muted,
    onSecondary = C.Canvas,
    secondaryContainer = C.Surface2,
    onSecondaryContainer = C.Text,
    tertiary = C.Amber,
    background = C.Canvas,
    onBackground = C.Text,
    surface = C.Canvas,
    onSurface = C.Text,
    surfaceVariant = C.Surface,
    onSurfaceVariant = C.Muted,
    surfaceContainer = C.Surface,
    surfaceContainerLow = C.Surface,
    surfaceContainerHigh = C.Surface2,
    surfaceContainerHighest = C.Surface2,
    surfaceContainerLowest = C.Canvas,
    outline = C.Line,
    outlineVariant = C.Line,
    error = C.Danger,
    onError = C.Canvas,
)

private val typography = Typography(
    displayLarge = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    displayMedium = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
