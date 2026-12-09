package tr.edu.ktu.galeri.v2.ui.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GallerySpacing {
    val xs = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
    val xlarge = 32.dp
    val touch = 48.dp
    val tileMin = 104.dp
}

private val light = lightColorScheme(
    primary = Color(0xFF245D52), onPrimary = Color.White,
    primaryContainer = Color(0xFFCCEDE1), onPrimaryContainer = Color(0xFF103D35),
    secondary = Color(0xFF52616A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFE8EC), onSecondaryContainer = Color(0xFF24363E),
    background = Color(0xFFFAFAF7), onBackground = Color(0xFF17201E),
    surface = Color(0xFFFAFAF7), onSurface = Color(0xFF17201E),
    surfaceVariant = Color(0xFFE0E8E3), onSurfaceVariant = Color(0xFF43534E),
    outline = Color(0xFF718078)
)
private val dark = darkColorScheme(
    primary = Color(0xFF9DD5C6), onPrimary = Color(0xFF123E35),
    primaryContainer = Color(0xFF24574B), onPrimaryContainer = Color(0xFFD4F2E8),
    secondary = Color(0xFFBACBD5), onSecondary = Color(0xFF263840),
    secondaryContainer = Color(0xFF394950), onSecondaryContainer = Color(0xFFDEEAF0),
    background = Color(0xFF121917), onBackground = Color(0xFFE1EAE5),
    surface = Color(0xFF121917), onSurface = Color(0xFFE1EAE5),
    surfaceVariant = Color(0xFF35453E), onSurfaceVariant = Color(0xFFC1D0C8),
    outline = Color(0xFF8A9B91)
)
private val type = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
)
private val shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GalleryTheme(darkMode: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkMode) dark else light, typography = type, shapes = shapes, content = content)
}
