package gr.morningreader.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** «Φθινοπωρινά φύλλα»: ένα σταθερό θέμα, ανεξάρτητο από το σκούρο θέμα του κινητού. */
object Autumn {
    val frame = Color(0xFF7A4A25)
    val onFrame = Color(0xFFFFF6E3)
    val paper = Color(0xFFEFE3CB)
    val card = Color(0xFFFFFAEF)
    val border = Color(0xFFD9C5A0)
    val header = Color(0xFF66702F)
}

private val colors = lightColorScheme(
    primary = Color(0xFF55601F),
    onPrimary = Color.White,
    surface = Autumn.paper,
    onSurface = Color(0xFF33241A),
    onSurfaceVariant = Color(0xFF6E5B4A),
    background = Autumn.paper,
    onBackground = Color(0xFF33241A),
    surfaceContainerHigh = Autumn.card,
    secondaryContainer = Autumn.border,
    outline = Autumn.frame,
    inverseSurface = Color(0xFF33241A),
    inverseOnSurface = Autumn.onFrame,
)

@Composable
fun AutumnTheme(content: @Composable () -> Unit) = MaterialTheme(colors, content = content)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun autumnTopBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Autumn.frame,
    titleContentColor = Autumn.onFrame,
    navigationIconContentColor = Autumn.onFrame,
    actionIconContentColor = Autumn.onFrame,
)
