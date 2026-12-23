package app.billing.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Green matches the launcher icon. The tertiary colour marks incoming money.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1B5E4B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBDF),
    onPrimaryContainer = Color(0xFF06382A),
    secondary = Color(0xFF4C635A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE8E1),
    onSecondaryContainer = Color(0xFF1C2F27),
    tertiary = Color(0xFF14713F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3F1DD),
    onTertiaryContainer = Color(0xFF07401F),
    background = Color(0xFFF5F8F6),
    onBackground = Color(0xFF17201C),
    surface = Color(0xFFF5F8F6),
    onSurface = Color(0xFF17201C),
    surfaceVariant = Color(0xFFE1E9E4),
    onSurfaceVariant = Color(0xFF46534D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEDF2EF),
    surfaceContainerHigh = Color(0xFFE8EEEA),
    surfaceContainerHighest = Color(0xFFE1E9E4),
    outline = Color(0xFF74827B),
    outlineVariant = Color(0xFFCBD5CF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD5BC),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF17503F),
    onPrimaryContainer = Color(0xFFCDEBDF),
    secondary = Color(0xFFB4CCC1),
    onSecondary = Color(0xFF20352C),
    secondaryContainer = Color(0xFF33463E),
    onSecondaryContainer = Color(0xFFDCE8E1),
    tertiary = Color(0xFF86D9A3),
    onTertiary = Color(0xFF00391B),
    tertiaryContainer = Color(0xFF17502F),
    onTertiaryContainer = Color(0xFFD3F1DD),
    background = Color(0xFF101613),
    onBackground = Color(0xFFE0E6E2),
    surface = Color(0xFF101613),
    onSurface = Color(0xFFE0E6E2),
    surfaceVariant = Color(0xFF3B4741),
    onSurfaceVariant = Color(0xFFBBC8C1),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF19211D),
    surfaceContainer = Color(0xFF1D2521),
    surfaceContainerHigh = Color(0xFF27302B),
    surfaceContainerHighest = Color(0xFF323B36),
    outline = Color(0xFF86948D),
    outlineVariant = Color(0xFF3B4741),
)

private val BillingShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun BillingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = BillingShapes,
        content = content,
    )
}
