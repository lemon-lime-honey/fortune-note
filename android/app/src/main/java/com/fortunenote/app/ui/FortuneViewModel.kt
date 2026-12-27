package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.BackupDataSource
import com.fortunenote.app.data.CreateHoraryRequest
import com.fortunenote.app.data.CreateProfileRequest
import com.fortunenote.app.data.FortuneRepository
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.ProfileDataSource
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.ui.screens.HoraryDetailUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FortuneHomeUiState(
    val allProfiles: List<ProfileDto> = emptyList(),
    val horaryList: List<HoraryDto> = emptyList(),
    val displayedProfiles: List<ProfileDto> = emptyList(),
    val displayedHorary: List<HoraryDto> = emptyList(),
    val searchQuery: String = ""
)

class FortuneViewModel(
    private val repository: FortuneRepository
) : ViewModel() {
    val profileDataSource: ProfileDataSource get() = repository.profiles
    val backupDataSource: BackupDataSource get() = repository.backup

    private val allProfilesFlow = MutableStateFlow<List<ProfileDto>>(emptyList())
    private val horaryListFlow = MutableStateFlow<List<HoraryDto>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")

    val homeState: StateFlow<FortuneHomeUiState> = combine(
        allProfilesFlow,
        horaryListFlow,
        searchQueryFlow
    ) { profiles, horaries, rawQuery ->
        val q = rawQuery.trim()
        if (q.isEmpty()) {
            FortuneHomeUiState(
                allProfiles = profiles,
                horaryList = horaries,
                displayedProfiles = profiles,
                displayedHorary = horaries,
                searchQuery = rawQuery
            )
        } else {
            val nameById = profiles.associate { it.id to it.name }
            val filteredProfiles = profiles.filter {
                it.name.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true)
            }
            val filteredHorary = horaries.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.category.contains(q, ignoreCase = true) ||
                    item.questionText.contains(q, ignoreCase = true) ||
                    item.resultNotes.contains(q, ignoreCase = true) ||
                    (item.querentProfileId?.let { nameById[it]?.contains(q, ignoreCase = true) } == true)
            }
            FortuneHomeUiState(
                allProfiles = profiles,
                horaryList = horaries,
                displayedProfiles = filteredProfiles,
                displayedHorary = filteredHorary,
                searchQuery = rawQuery
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FortuneHomeUiState())

    private val _horaryDetailState = MutableStateFlow(HoraryDetailUiState())
    val horaryDetailState: StateFlow<HoraryDetailUiState> = _horaryDetailState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            repository.profiles.listProfiles().onSuccess { profiles ->
                allProfilesFlow.value = profiles
            }
            repository.horary.listHorary().onSuccess { horaries ->
                horaryListFlow.value = horaries
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun saveProfile(
        editId: String?,
        request: CreateProfileRequest,
        fallbackError: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (editId != null) {
                repository.profiles.updateProfile(editId, request)
            } else {
                repository.profiles.createProfile(request)
            }
            result.onSuccess {
                refreshAll()
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: fallbackError)
            }
        }
    }

    fun deleteProfile(id: String, fallbackError: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.profiles.deleteProfile(id).onSuccess {
                refreshAll()
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: fallbackError)
            }
        }
    }

    fun saveHorary(
        editId: String?,
        request: CreateHoraryRequest,
        fallbackError: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (editId != null) {
                repository.horary.updateHorary(editId, request)
            } else {
                repository.horary.createHorary(request)
            }
            result.onSuccess {
                refreshAll()
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: fallbackError)
            }
        }
    }

    fun deleteHorary(id: String, fallbackError: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.horary.deleteHorary(id).onSuccess {
                refreshAll()
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: fallbackError)
            }
        }
    }

    fun loadHoraryDetail(id: String, fallbackError: String) {
        viewModelScope.launch {
            _horaryDetailState.value = HoraryDetailUiState(isLoading = true)
            repository.horary.calculateDetailBundle(id)
                .onSuccess { bundle ->
                    _horaryDetailState.value = HoraryDetailUiState(
                        western = bundle.western,
                        vedic = bundle.vedic,
                        westernMarkdown = bundle.westernMarkdown,
                        prashnaMarkdown = bundle.prashnaMarkdown,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                .onFailure { err ->
                    _horaryDetailState.value = HoraryDetailUiState(
                        isLoading = false,
                        errorMessage = err.message ?: fallbackError
                    )
                }
        }
    }

    companion object {
        fun factory(repository: FortuneRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FortuneViewModel(repository) as T
                }
            }
    }
}
