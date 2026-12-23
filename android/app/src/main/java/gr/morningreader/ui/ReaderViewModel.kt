package gr.morningreader.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import gr.morningreader.App
import gr.morningreader.work.Schedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class ReaderViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as App).repository

    val entries = repository.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val refreshing = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val feedUrl get() = repository.feedUrl

    init {
        viewModelScope.launch { repository.seedIfEmpty() }
    }

    /** Στο άνοιγμα: καλύπτει ώρα που χάθηκε, π.χ. κλειστό κινητό ή χωρίς δίκτυο. */
    fun refreshIfStale() {
        if (Schedule.isStale(repository.lastSuccess, Instant.now())) refresh()
    }

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            try {
                repository.refresh().onFailure { message.value = "Μερική ή πλήρης αποτυχία ανανέωσης: ${it.message}" }
            } finally {
                refreshing.value = false
            }
        }
    }

    fun saveFeedUrl(url: String) {
        repository.feedUrl = url
        refresh()
    }
}
