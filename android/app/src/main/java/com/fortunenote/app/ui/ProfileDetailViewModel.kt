package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.PredictiveSuiteRequestDto
import com.fortunenote.app.data.ProfileDataSource
import com.fortunenote.app.data.SajuCalculationOutputDto
import com.fortunenote.app.data.VedicCalculationOutputDto
import com.fortunenote.app.data.WesternCalculationOutputDto
import com.fortunenote.app.data.WesternHouseSystemDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChartErrorMessages(
    val sajuFailed: String,
    val westernFailed: String,
    val vedicFailed: String
)

data class ProfileDetailChartsState(
    val profileId: String = "",
    val profileStamp: String = "",
    val sajuOutput: SajuCalculationOutputDto? = null,
    val isSajuLoading: Boolean = false,
    val sajuError: String? = null,
    val westernOutput: WesternCalculationOutputDto? = null,
    val isWesternLoading: Boolean = false,
    val westernError: String? = null,
    val loadedWesternHouse: WesternHouseSystemDto? = null,
    val vedicOutput: VedicCalculationOutputDto? = null,
    val isVedicLoading: Boolean = false,
    val vedicError: String? = null,
    val predictiveData: PredictiveSuiteData? = null,
    val isPredictiveLoading: Boolean = false,
    val loadedPredictiveRequest: PredictiveSuiteRequestDto? = null
)

class ProfileDetailViewModel(
    private val profileDataSource: ProfileDataSource,
    private val errorMessages: ChartErrorMessages
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileDetailChartsState())
    val state: StateFlow<ProfileDetailChartsState> = _state.asStateFlow()

    private var sajuJob: Job? = null
    private var westernJob: Job? = null
    private var vedicJob: Job? = null
    private var predictiveJob: Job? = null

    fun bindProfile(profileId: String, updatedAt: String) {
        val current = _state.value
        if (current.profileId == profileId && current.profileStamp == updatedAt) return
        sajuJob?.cancel()
        westernJob?.cancel()
        vedicJob?.cancel()
        predictiveJob?.cancel()
        _state.value = ProfileDetailChartsState(profileId = profileId, profileStamp = updatedAt)
        loadSaju(force = true)
    }

    fun loadSaju(force: Boolean = false) {
        val id = _state.value.profileId
        if (id.isEmpty()) return
        if (!force && (_state.value.sajuOutput != null || _state.value.isSajuLoading)) return
        sajuJob?.cancel()
        sajuJob = viewModelScope.launch {
            _state.update { it.copy(isSajuLoading = true, sajuError = null) }
            profileDataSource.calculateSaju(id)
                .onSuccess { out -> _state.update { it.copy(sajuOutput = out, isSajuLoading = false) } }
                .onFailure { err ->
                    _state.update {
                        it.copy(isSajuLoading = false, sajuError = err.message ?: errorMessages.sajuFailed)
                    }
                }
        }
    }

    fun ensureWesternLoaded(houseSystem: WesternHouseSystemDto, force: Boolean = false) {
        val current = _state.value
        if (current.profileId.isEmpty()) return
        if (!force && current.westernOutput != null && current.loadedWesternHouse == houseSystem) return
        if (!force && current.isWesternLoading && current.loadedWesternHouse == houseSystem) return
        westernJob?.cancel()
        westernJob = viewModelScope.launch {
            _state.update { it.copy(isWesternLoading = true, westernError = null, loadedWesternHouse = houseSystem) }
            profileDataSource.calculateWestern(current.profileId, houseSystem)
                .onSuccess { out ->
                    _state.update { it.copy(westernOutput = out, isWesternLoading = false, loadedWesternHouse = houseSystem) }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isWesternLoading = false,
                            westernError = err.message ?: errorMessages.westernFailed,
                            loadedWesternHouse = null
                        )
                    }
                }
        }
    }

    fun ensureVedicLoaded(force: Boolean = false) {
        val current = _state.value
        if (current.profileId.isEmpty()) return
        if (!force && (current.vedicOutput != null || current.isVedicLoading)) return
        vedicJob?.cancel()
        vedicJob = viewModelScope.launch {
            _state.update { it.copy(isVedicLoading = true, vedicError = null) }
            profileDataSource.calculateVedic(current.profileId)
                .onSuccess { out -> _state.update { it.copy(vedicOutput = out, isVedicLoading = false) } }
                .onFailure { err ->
                    _state.update { it.copy(isVedicLoading = false, vedicError = err.message ?: errorMessages.vedicFailed) }
                }
        }
    }

    fun ensurePredictiveLoaded(request: PredictiveSuiteRequestDto) {
        val current = _state.value
        if (current.profileId.isEmpty()) return
        if (current.predictiveData != null && current.loadedPredictiveRequest == request) return
        if (current.isPredictiveLoading && current.loadedPredictiveRequest == request) return
        predictiveJob?.cancel()
        predictiveJob = viewModelScope.launch {
            _state.update { it.copy(isPredictiveLoading = true, loadedPredictiveRequest = request) }
            profileDataSource.calculatePredictiveSuite(current.profileId, request)
                .onSuccess { suite ->
                    _state.update {
                        it.copy(predictiveData = suite, isPredictiveLoading = false, loadedPredictiveRequest = request)
                    }
                }
                .onFailure {
                    _state.update { it.copy(isPredictiveLoading = false, loadedPredictiveRequest = null) }
                }
        }
    }

    companion object {
        fun factory(
            profileDataSource: ProfileDataSource,
            errorMessages: ChartErrorMessages
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProfileDetailViewModel(profileDataSource, errorMessages) as T
                }
            }
    }
}
