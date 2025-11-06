// ui/theme/Theme.kt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.sharemate.ui.theme.ErrorRed
import com.example.sharemate.ui.theme.OnSurfaceDark
import com.example.sharemate.ui.theme.OnSurfaceVariantDark
import com.example.sharemate.ui.theme.OutlineDark
import com.example.sharemate.ui.theme.OutlineVariantDark
import com.example.sharemate.ui.theme.PrimaryDark
import com.example.sharemate.ui.theme.PrimaryDarkContainer
import com.example.sharemate.ui.theme.SecondaryDark
import com.example.sharemate.ui.theme.SecondaryDarkContainer
import com.example.sharemate.ui.theme.SurfaceDark
import com.example.sharemate.ui.theme.SurfaceHighDark
import com.example.sharemate.ui.theme.SurfaceVariantDark
import com.example.sharemate.ui.theme.TertiaryDark
import com.example.sharemate.ui.theme.TertiaryDarkContainer

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = Color(0xFF000000),
    primaryContainer = PrimaryDarkContainer,
    onPrimaryContainer = PrimaryDark,
    secondary = SecondaryDark,
    onSecondary = Color(0xFF1A0033),
    secondaryContainer = SecondaryDarkContainer,
    onSecondaryContainer = SecondaryDark,
    tertiary = TertiaryDark,
    onTertiary = Color(0xFF331100),
    tertiaryContainer = TertiaryDarkContainer,
    onTertiaryContainer = TertiaryDark,
    error = ErrorRed,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = ErrorRed,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceVariantDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceHighDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    scrim = Color(0xFF000000).copy(alpha = 0.4f),
    surfaceTint = PrimaryDark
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
