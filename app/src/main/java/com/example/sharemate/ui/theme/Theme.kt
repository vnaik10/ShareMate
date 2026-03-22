// ui/theme/Theme.kt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.sharemate.ui.theme.BackgroundDark
import com.example.sharemate.ui.theme.DeepBlue
import com.example.sharemate.ui.theme.ErrorRed30
import com.example.sharemate.ui.theme.ErrorRed90
import com.example.sharemate.ui.theme.LightBlue
import com.example.sharemate.ui.theme.NeutralDark
import com.example.sharemate.ui.theme.NeutralLight
import com.example.sharemate.ui.theme.OutlineVariantColor
import com.example.sharemate.ui.theme.ScrimColor
import com.example.sharemate.ui.theme.SoftGray
import com.example.sharemate.ui.theme.SolarGold
import com.example.sharemate.ui.theme.SolarOrange
import com.example.sharemate.ui.theme.SolarOrangeDark
import com.example.sharemate.ui.theme.SolarYellow
import com.example.sharemate.ui.theme.SurfaceDark
import com.example.sharemate.ui.theme.SurfaceVariantDark

private val DarkColorScheme = darkColorScheme(
    primary = SolarOrange,
    onPrimary = Color.Black,
    primaryContainer = SolarOrangeDark,
    onPrimaryContainer = Color.White, // Fixed: White text on Dark Orange
    secondary = LightBlue,
    onSecondary = Color.Black,
    secondaryContainer = DeepBlue,
    onSecondaryContainer = Color.White, // Fixed: White text on Deep Blue
    tertiary = SolarYellow,
    onTertiary = Color.Black,
    tertiaryContainer = SolarGold,
    onTertiaryContainer = Color.Black, // Fixed: Black text on Gold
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

@Composable
fun ShareMateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
