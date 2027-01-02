package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.HoraryCalculationDataSource
import com.fortunenote.app.data.VedicChartData
import com.fortunenote.app.data.WesternChartData
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HoraryDetailUiState(
    val western: WesternChartData? = null,
    val vedic: VedicChartData? = null,
    val westernMarkdown: String? = null,
    val prashnaMarkdown: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class HoraryDetailViewModel(
    private val horaryCalculation: HoraryCalculationDataSource
) : ViewModel() {
    private val _state = MutableStateFlow(HoraryDetailUiState())
    val state: StateFlow<HoraryDetailUiState> = _state.asStateFlow()

    private var boundId: String = ""
    private var boundStamp: String = ""
    private var loadJob: Job? = null

    fun bindHorary(id: String, updatedAt: String, fallbackError: String) {
        if (boundId == id && boundStamp == updatedAt && (_state.value.western != null || _state.value.isLoading)) {
            if (loadJob != null || _state.value.western != null) return
        }
        boundId = id
        boundStamp = updatedAt
        loadInternal(id, fallbackError)
    }

    fun retry(fallbackError: String) {
        if (boundId.isEmpty()) return
        loadInternal(boundId, fallbackError)
    }

    private fun loadInternal(id: String, fallbackError: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = HoraryDetailUiState(isLoading = true)
            horaryCalculation.calculateDetailBundle(id)
                .onSuccess { bundle ->
                    _state.value = HoraryDetailUiState(
                        western = bundle.western,
                        vedic = bundle.vedic,
                        westernMarkdown = bundle.westernMarkdown,
                        prashnaMarkdown = bundle.prashnaMarkdown,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                .onFailure { err ->
                    _state.value = HoraryDetailUiState(
                        isLoading = false,
                        errorMessage = err.message ?: fallbackError
                    )
                }
        }
    }

    companion object {
        fun factory(horaryCalculation: HoraryCalculationDataSource): ViewModelProvider.Factory =
            singleViewModelFactory { HoraryDetailViewModel(horaryCalculation) }
    }
}
