package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.PredictiveSuiteRequestDto
import com.fortunenote.app.data.ProfileCalculationDataSource
import com.fortunenote.app.data.ProfileMarkdownExportDataSource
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
import java.util.EnumMap

data class ChartErrorMessages(
    val sajuFailed: String,
    val westernFailed: String,
    val vedicFailed: String,
    val predictiveFailed: String
)

data class ProfileDetailChartsState(
    val profileId: String = "",
    val profileStamp: String = "",
    val saju: AsyncResourceState<SajuCalculationOutputDto, Unit> = AsyncResourceState(),
    val western: AsyncResourceState<WesternCalculationOutputDto, WesternHouseSystemDto> = AsyncResourceState(),
    val vedic: AsyncResourceState<VedicCalculationOutputDto, Unit> = AsyncResourceState(),
    val predictive: AsyncResourceState<PredictiveSuiteData, PredictiveSuiteRequestDto> = AsyncResourceState(),
    val isExportingMarkdown: Boolean = false
)

private enum class ChartLoadSlot {
    SAJU,
    WESTERN,
    VEDIC,
    PREDICTIVE
}

private class DomainSlotSpec<T, K>(
    val slot: ChartLoadSlot,
    val select: (ProfileDetailChartsState) -> AsyncResourceState<T, K>,
    val update: (ProfileDetailChartsState, AsyncResourceState<T, K>) -> ProfileDetailChartsState,
    val selectError: (ChartErrorMessages) -> String
)

class ProfileDetailViewModel(
    private val calculationSource: ProfileCalculationDataSource,
    private val markdownExporter: ProfileMarkdownExportDataSource,
    private val errorMessages: ChartErrorMessages
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileDetailChartsState())
    val state: StateFlow<ProfileDetailChartsState> = _state.asStateFlow()

    private val jobs = EnumMap<ChartLoadSlot, Job>(ChartLoadSlot::class.java)

    fun bindProfile(profileId: String, updatedAt: String) {
        val current = _state.value
        if (current.profileId == profileId && current.profileStamp == updatedAt) return
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        _state.value = ProfileDetailChartsState(profileId = profileId, profileStamp = updatedAt)
        loadSaju(force = true)
    }

    fun loadSaju(force: Boolean = false) =
        launchDomainLoad(SAJU_SLOT, Unit, force) { calculationSource.calculateSaju(it) }

    fun ensureWesternLoaded(houseSystem: WesternHouseSystemDto, force: Boolean = false) =
        launchDomainLoad(WESTERN_SLOT, houseSystem, force) {
            calculationSource.calculateWestern(it, houseSystem)
        }

    fun ensureVedicLoaded(force: Boolean = false) =
        launchDomainLoad(VEDIC_SLOT, Unit, force) { calculationSource.calculateVedic(it) }

    fun ensurePredictiveLoaded(request: PredictiveSuiteRequestDto, force: Boolean = false) =
        launchDomainLoad(PREDICTIVE_SLOT, request, force) {
            calculationSource.calculatePredictiveSuite(it, request)
        }

    fun exportSelectiveMarkdown(
        houseSystem: WesternHouseSystemDto?,
        predictiveTarget: PredictiveSuiteRequestDto?,
        selection: DomainCopySelection,
        fallbackError: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val current = _state.value
        val profileId = current.profileId
        if (profileId.isEmpty() || current.isExportingMarkdown) return
        viewModelScope.launch {
            _state.update { it.copy(isExportingMarkdown = true) }
            val result = selection.exportFrom(
                exporter = markdownExporter,
                profileId = profileId,
                houseSystem = houseSystem,
                predictiveTarget = predictiveTarget
            )
            _state.update { it.copy(isExportingMarkdown = false) }
            result
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: fallbackError) }
        }
    }

    private fun <T, K> launchDomainLoad(
        spec: DomainSlotSpec<T, K>,
        key: K,
        force: Boolean,
        loader: suspend (String) -> Result<T>
    ) {
        val current = _state.value
        val profileId = current.profileId
        if (profileId.isEmpty()) return
        val existing = spec.select(current)
        if (!force && existing.loadedKey == key && (existing.data != null || existing.isLoading)) return
        jobs.remove(spec.slot)?.cancel()
        jobs[spec.slot] = viewModelScope.launch {
            _state.update { s ->
                spec.update(s, spec.select(s).copy(isLoading = true, error = null, loadedKey = key))
            }
            loader(profileId)
                .onSuccess { out ->
                    _state.update { s ->
                        spec.update(s, AsyncResourceState(data = out, isLoading = false, error = null, loadedKey = key))
                    }
                }
                .onFailure { err ->
                    val fallbackError = spec.selectError(errorMessages)
                    _state.update { s ->
                        spec.update(
                            s,
                            spec.select(s).copy(
                                isLoading = false,
                                error = err.message ?: fallbackError,
                                loadedKey = null
                            )
                        )
                    }
                }
        }
    }

    companion object {
        private val SAJU_SLOT = DomainSlotSpec<SajuCalculationOutputDto, Unit>(
            slot = ChartLoadSlot.SAJU,
            select = { it.saju },
            update = { s, res -> s.copy(saju = res) },
            selectError = { it.sajuFailed }
        )

        private val WESTERN_SLOT = DomainSlotSpec<WesternCalculationOutputDto, WesternHouseSystemDto>(
            slot = ChartLoadSlot.WESTERN,
            select = { it.western },
            update = { s, res -> s.copy(western = res) },
            selectError = { it.westernFailed }
        )

        private val VEDIC_SLOT = DomainSlotSpec<VedicCalculationOutputDto, Unit>(
            slot = ChartLoadSlot.VEDIC,
            select = { it.vedic },
            update = { s, res -> s.copy(vedic = res) },
            selectError = { it.vedicFailed }
        )

        private val PREDICTIVE_SLOT = DomainSlotSpec<PredictiveSuiteData, PredictiveSuiteRequestDto>(
            slot = ChartLoadSlot.PREDICTIVE,
            select = { it.predictive },
            update = { s, res -> s.copy(predictive = res) },
            selectError = { it.predictiveFailed }
        )

        fun factory(
            calculationSource: ProfileCalculationDataSource,
            markdownExporter: ProfileMarkdownExportDataSource,
            errorMessages: ChartErrorMessages
        ): ViewModelProvider.Factory =
            singleViewModelFactory {
                ProfileDetailViewModel(calculationSource, markdownExporter, errorMessages)
            }
    }
}
