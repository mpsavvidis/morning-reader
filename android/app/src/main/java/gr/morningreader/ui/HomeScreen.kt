package gr.morningreader.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gr.morningreader.data.Entry
import gr.morningreader.work.Schedule
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val cardShape = RoundedCornerShape(14.dp)
private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale("el"))
private fun Instant.display() = atZone(Schedule.zone).format(dateFormat)

fun share(context: Context, title: String?, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, listOfNotNull(title, url).joinToString("\n"))
    if (title != null) send.putExtra(Intent.EXTRA_SUBJECT, title)
    context.startActivity(Intent.createChooser(send, "Κοινοποίηση"))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(viewModel: ReaderViewModel, onOpen: (url: String, isArticle: Boolean) -> Unit) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); viewModel.message.value = null }
    }

    Scaffold(
        containerColor = Autumn.frame,
        contentColor = MaterialTheme.colorScheme.onSurface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = autumnTopBarColors(),
                title = {
                    Text("Πρωινός Αναγνώστης", fontWeight = FontWeight.Bold)
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !refreshing) {
                        Icon(Icons.Default.Refresh, "Ανανέωση")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, "Ρυθμίσεις")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier.padding(padding).padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                .fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Autumn.paper),
        ) {
            val list = entries
            if (list != null && list.isEmpty()) {
                Text(
                    "Δεν υπάρχουν άρθρα ακόμα. Πάτησε Ανανέωση.",
                    Modifier.align(Alignment.Center).padding(32.dp),
                )
            } else if (list != null) {
                LazyColumn(Modifier.fillMaxSize(), rememberLazyListState(), PaddingValues(bottom = 10.dp)) {
                    list.groupBy { it.sourceId }.forEach { (id, group) ->
                        stickyHeader(key = id) { SourceHeader(group.first(), onClick = { onOpen(group.first().home, false) }) }
                        items(group, key = { "${it.sourceId}/${it.author}" }) { entry ->
                            EntryRow(entry, onOpen, onShare = { share(context, entry.title, it) })
                        }
                    }
                }
            }
            if (refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }

    if (showSettings) SettingsDialog(
        initial = viewModel.feedUrl,
        onSave = { viewModel.saveFeedUrl(it); showSettings = false },
        onKathimerini = { showSettings = false; onOpen("https://www.kathimerini.gr/", false) },
        onDismiss = { showSettings = false },
    )
}

@Composable
private fun SourceHeader(source: Entry, onClick: () -> Unit) {
    val time = if (source.collectedAt > 0) Instant.ofEpochMilli(source.collectedAt).display() else "—"
    // Το φόντο κρύβει τις κάρτες που περνούν από κάτω, γιατί η κεφαλίδα μένει σταθερή πάνω.
    Box(Modifier.fillMaxWidth().background(Autumn.paper).padding(start = 10.dp, top = 10.dp, end = 10.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Autumn.header,
            contentColor = Color.White,
        ) {
            Column(Modifier.padding(16.dp, 8.dp)) {
                Text(source.sourceName, fontWeight = FontWeight.Bold)
                Text(
                    "Ενημέρωση: $time" + if (source.viaGoogleNews) " · μέσω Google News" else "",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, onOpen: (url: String, isArticle: Boolean) -> Unit, onShare: (String) -> Unit) {
    val url = entry.url
    val target = url ?: entry.page ?: entry.home
    Row(
        Modifier.padding(start = 10.dp, top = 8.dp, end = 10.dp).fillMaxWidth()
            .clip(cardShape).background(Autumn.card).border(1.dp, Autumn.border, cardShape)
            .clickable { onOpen(target, url != null) }
            .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(entry.title ?: if (entry.page != null) "Άνοιγμα στήλης γνώμης" else "Δεν βρέθηκε άρθρο", style = MaterialTheme.typography.bodyLarge)
            entry.publishedAt?.let {
                Text(
                    Instant.ofEpochMilli(it).display(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (url != null) IconButton(onClick = { onShare(url) }) {
            Icon(Icons.Default.Share, "Κοινοποίηση άρθρου: ${entry.title}", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SettingsDialog(initial: String, onSave: (String) -> Unit, onKathimerini: () -> Unit, onDismiss: () -> Unit) {
    var url by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ρυθμίσεις") },
        text = {
            Column {
                OutlinedTextField(url, { url = it }, label = { Text("Διεύθυνση articles.json (προαιρετική)") })
                TextButton(onClick = onKathimerini, Modifier.padding(top = 8.dp)) { Text("Σύνδεση στην Καθημερινή") }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(url) }) { Text("Αποθήκευση") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Άκυρο") } },
    )
}
