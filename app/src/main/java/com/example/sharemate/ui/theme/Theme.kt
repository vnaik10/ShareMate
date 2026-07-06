// ui/theme/Theme.kt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.sharemate.ui.theme.*

private val DarkColorScheme = darkColorScheme(
    primary = SolarOrange,
    onPrimary = Color.Black,
    primaryContainer = SolarOrangeDark,
    onPrimaryContainer = Color.White,
    secondary = LightBlue,
    onSecondary = Color.Black,
    secondaryContainer = DeepBlue,
    onSecondaryContainer = Color.White,
    tertiary = SolarYellow,
    onTertiary = Color.Black,
    tertiaryContainer = SolarGold,
    onTertiaryContainer = Color.Black,
    error = ErrorRed90,
    onError = Color.White,
    errorContainer = ErrorRed30,
    onErrorContainer = ErrorRed90,
    background = BackgroundDark,
    onBackground = NeutralLight,
    surface = SurfaceDark,
    onSurface = NeutralLight,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = SoftGray,
    outline = NeutralDark,
    outlineVariant = OutlineVariantColor,
    scrim = ScrimColor,
    inverseSurface = NeutralLight,
    inverseOnSurface = NeutralDark,
    inversePrimary = SolarOrangeDark,
    surfaceTint = SolarOrange
)

private val LightColorScheme = lightColorScheme(
    primary = SolarOrange,
    onPrimary = Color.White,
    primaryContainer = SolarOrangeDark,
    onPrimaryContainer = Color.White,
    secondary = DeepBlue,
    onSecondary = Color.White,
    secondaryContainer = LightBlue,
    onSecondaryContainer = Color.Black,
    tertiary = SolarGold,
    onTertiary = Color.Black,
    tertiaryContainer = SolarYellow,
    onTertiaryContainer = Color.Black,
    background = Color(0xFFFDFDFD),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFDFDFD),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    error = Color(0xFFB3261E),
    onError = Color.White
)

@Composable
fun ShareMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
