package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.CreateHoraryRequest
import com.fortunenote.app.data.CreateProfileRequest
import com.fortunenote.app.data.HoraryCrudDataSource
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.ProfileCrudDataSource
import com.fortunenote.app.data.ProfileDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FortuneHomeUiState(
    val allProfiles: List<ProfileDto> = emptyList(),
    val horaryList: List<HoraryDto> = emptyList(),
    val displayedProfiles: List<ProfileDto> = emptyList(),
    val displayedHorary: List<HoraryDto> = emptyList(),
    val searchQuery: String = ""
)

class FortuneViewModel(
    private val profileCrud: ProfileCrudDataSource,
    private val horaryCrud: HoraryCrudDataSource
) : ViewModel() {
    private val allProfilesFlow = MutableStateFlow<List<ProfileDto>>(emptyList())
    private val horaryListFlow = MutableStateFlow<List<HoraryDto>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")
    private val refreshMutex = Mutex()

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

    init {
        refreshAll()
    }

    suspend fun refreshAllAwait() {
        refreshMutex.withLock {
            profileCrud.listProfiles().onSuccess { profiles ->
                allProfilesFlow.value = profiles
            }
            horaryCrud.listHorary().onSuccess { horaries ->
                horaryListFlow.value = horaries
            }
        }
    }

    fun refreshAll(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            refreshAllAwait()
            onComplete?.invoke()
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
    ) = executeCrudMutation(fallbackError, onSuccess, onError) {
        if (editId != null) profileCrud.updateProfile(editId, request) else profileCrud.createProfile(request)
    }

    fun deleteProfile(id: String, fallbackError: String, onSuccess: () -> Unit, onError: (String) -> Unit) =
        executeCrudMutation(fallbackError, onSuccess, onError) {
            profileCrud.deleteProfile(id)
        }

    fun saveHorary(
        editId: String?,
        request: CreateHoraryRequest,
        fallbackError: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = executeCrudMutation(fallbackError, onSuccess, onError) {
        if (editId != null) horaryCrud.updateHorary(editId, request) else horaryCrud.createHorary(request)
    }

    fun deleteHorary(id: String, fallbackError: String, onSuccess: () -> Unit, onError: (String) -> Unit) =
        executeCrudMutation(fallbackError, onSuccess, onError) {
            horaryCrud.deleteHorary(id)
        }

    private fun <T> executeCrudMutation(
        fallbackError: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        action: suspend () -> Result<T>
    ) {
        viewModelScope.launch {
            action()
                .onSuccess {
                    refreshAllAwait()
                    onSuccess()
                }
                .onFailure { err ->
                    onError(err.message ?: fallbackError)
                }
        }
    }

    companion object {
        fun factory(
            profileCrud: ProfileCrudDataSource,
            horaryCrud: HoraryCrudDataSource
        ): ViewModelProvider.Factory =
            singleViewModelFactory { FortuneViewModel(profileCrud, horaryCrud) }
    }
}
