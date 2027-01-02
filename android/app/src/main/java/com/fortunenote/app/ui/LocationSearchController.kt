package com.fortunenote.app.ui

import com.fortunenote.app.data.CachedLocation
import com.fortunenote.app.data.LocationSearcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LocationSearchFeedback {
    NO_RESULTS,
    ONLINE_FAILED
}

data class LocationSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val locations: List<CachedLocation> = emptyList(),
    val feedback: LocationSearchFeedback? = null
)

class LocationSearchController(
    private val searcher: LocationSearcher,
    private val scope: CoroutineScope,
    private val directCoordTemplate: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val _state = MutableStateFlow(LocationSearchUiState())
    val state: StateFlow<LocationSearchUiState> = _state.asStateFlow()

    private var searchSeq: Int = 0
    private var activeJob: Job? = null

    init {
        loadLocal("")
    }

    fun onQueryChange(newQuery: String) {
        _state.update { it.copy(query = newQuery, isSearching = false) }
        loadLocal(newQuery)
    }

    fun clearQuery() {
        onQueryChange("")
    }

    fun consumeFeedback() {
        _state.update { it.copy(feedback = null) }
    }

    fun executeOnlineSearch(): Boolean {
        val current = _state.value
        if (current.query.isBlank() || current.isSearching) return false
        val requestSeq = ++searchSeq
        val searchTarget = current.query
        activeJob?.cancel()
        _state.update { it.copy(isSearching = true, feedback = null) }
        activeJob = scope.launch {
            val onlineResult = searcher.searchOnline(searchTarget, directCoordTemplate)
            val localResults = withContext(ioDispatcher) {
                searcher.searchLocal(searchTarget, directCoordTemplate)
            }
            currentCoroutineContext().ensureActive()
            if (requestSeq != searchSeq) return@launch
            onlineResult
                .onSuccess { fetched ->
                    val merged = searcher.mergeLocations(fetched, localResults)
                    val feedback = if (fetched.isEmpty() && merged.isEmpty()) {
                        LocationSearchFeedback.NO_RESULTS
                    } else {
                        null
                    }
                    _state.update {
                        it.copy(locations = merged, isSearching = false, feedback = feedback)
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            locations = localResults,
                            isSearching = false,
                            feedback = LocationSearchFeedback.ONLINE_FAILED
                        )
                    }
                }
        }
        return true
    }

    private fun loadLocal(targetQuery: String) {
        val requestSeq = ++searchSeq
        activeJob?.cancel()
        activeJob = scope.launch {
            val local = withContext(ioDispatcher) {
                searcher.searchLocal(targetQuery, directCoordTemplate)
            }
            currentCoroutineContext().ensureActive()
            if (requestSeq == searchSeq) {
                _state.update { it.copy(locations = local, isSearching = false) }
            }
        }
    }
}
