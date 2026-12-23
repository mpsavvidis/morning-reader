package gr.morningreader

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import gr.morningreader.ui.AutumnTheme
import gr.morningreader.ui.HomeScreen
import gr.morningreader.ui.ReaderScreen
import gr.morningreader.ui.ReaderViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ReaderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ανοιχτόχρωμα εικονίδια συστήματος, αφού γύρω γύρω είναι πάντα καφέ.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            AutumnTheme {
                var openUrl by rememberSaveable { mutableStateOf<String?>(null) }
                var isArticle by rememberSaveable { mutableStateOf(false) }
                val url = openUrl
                if (url == null) HomeScreen(viewModel, onOpen = { link, article -> openUrl = link; isArticle = article })
                else ReaderScreen(url, isArticle, onClose = { openUrl = null })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshIfStale()
    }
}
