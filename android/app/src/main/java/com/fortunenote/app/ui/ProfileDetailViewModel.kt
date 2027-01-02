package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.CalendarDateDto
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.PredictiveSuiteRequestDto
import com.fortunenote.app.data.ProfileCalculationDataSource
import com.fortunenote.app.data.ProfileMarkdownExportDataSource
import com.fortunenote.app.data.SajuCalculationOutputDto
import com.fortunenote.app.data.SajuMarkdownOptionsDto
import com.fortunenote.app.data.VedicCalculationOutputDto
import com.fortunenote.app.data.VedicMarkdownOptionsDto
import com.fortunenote.app.data.WesternCalculationOutputDto
import com.fortunenote.app.data.WesternHouseSystemDto
import com.fortunenote.app.data.WesternMarkdownOptionsDto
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

    fun loadSaju(force: Boolean = false) = launchDomainLoad(
        slot = ChartLoadSlot.SAJU,
        key = Unit,
        force = force,
        fallbackError = errorMessages.sajuFailed,
        selector = { it.saju },
        updater = { s, res -> s.copy(saju = res) },
        loader = { id -> calculationSource.calculateSaju(id) }
    )

    fun ensureWesternLoaded(houseSystem: WesternHouseSystemDto, force: Boolean = false) = launchDomainLoad(
        slot = ChartLoadSlot.WESTERN,
        key = houseSystem,
        force = force,
        fallbackError = errorMessages.westernFailed,
        selector = { it.western },
        updater = { s, res -> s.copy(western = res) },
        loader = { id -> calculationSource.calculateWestern(id, houseSystem) }
    )

    fun ensureVedicLoaded(force: Boolean = false) = launchDomainLoad(
        slot = ChartLoadSlot.VEDIC,
        key = Unit,
        force = force,
        fallbackError = errorMessages.vedicFailed,
        selector = { it.vedic },
        updater = { s, res -> s.copy(vedic = res) },
        loader = { id -> calculationSource.calculateVedic(id) }
    )

    fun ensurePredictiveLoaded(request: PredictiveSuiteRequestDto, force: Boolean = false) = launchDomainLoad(
        slot = ChartLoadSlot.PREDICTIVE,
        key = request,
        force = force,
        fallbackError = errorMessages.predictiveFailed,
        selector = { it.predictive },
        updater = { s, res -> s.copy(predictive = res) },
        loader = { id -> calculationSource.calculatePredictiveSuite(id, request) }
    )

    fun exportSelectiveMarkdown(
        houseSystem: WesternHouseSystemDto?,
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
            val result = when (selection) {
                is DomainCopySelection.Saju -> markdownExporter.exportSajuMarkdownSelective(
                    id = profileId,
                    options = SajuMarkdownOptionsDto(
                        includeMeta = selection.includeMeta,
                        includePillars = selection.includePillars,
                        includeDaeun = selection.includeDaeun
                    )
                )
                is DomainCopySelection.Western -> {
                    val targetDate = current.predictive.data?.let {
                        CalendarDateDto(year = it.targetYear, month = it.targetMonth, day = it.targetDay)
                    }
                    markdownExporter.exportWesternMarkdownSelective(
                        id = profileId,
                        houseSystem = houseSystem,
                        targetDate = targetDate,
                        options = WesternMarkdownOptionsDto(
                            includeMeta = selection.includeMeta,
                            includePlanets = selection.includePlanets,
                            includeAspects = selection.includeAspects,
                            includeDignities = selection.includeDignities,
                            includeMoon = selection.includeMoon,
                            includeHours = selection.includeHours,
                            includeDynamicAspects = selection.includeDynamicAspects,
                            includeReceptions = selection.includeReceptions,
                            includeStars = selection.includeStars,
                            includeParts = selection.includeParts,
                            includeProfection = selection.includeProfection && targetDate != null,
                            includeReturns = selection.includeReturns && targetDate != null,
                            includeProgressions = selection.includeProgressions && targetDate != null,
                            includeTransitsDirections = selection.includeTransitsDirections && targetDate != null
                        )
                    )
                }
                is DomainCopySelection.Vedic -> markdownExporter.exportVedicMarkdownSelective(
                    id = profileId,
                    options = VedicMarkdownOptionsDto(
                        includeMeta = selection.includeMeta,
                        includeRasi = selection.includeRasi,
                        includeIndicators = selection.includeIndicators,
                        includeVargas = selection.includeVargas,
                        includeDasha = selection.includeDasha
                    )
                )
            }
            _state.update { it.copy(isExportingMarkdown = false) }
            result
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: fallbackError) }
        }
    }

    private fun <T, K> launchDomainLoad(
        slot: ChartLoadSlot,
        key: K,
        force: Boolean,
        fallbackError: String,
        selector: (ProfileDetailChartsState) -> AsyncResourceState<T, K>,
        updater: (ProfileDetailChartsState, AsyncResourceState<T, K>) -> ProfileDetailChartsState,
        loader: suspend (String) -> Result<T>
    ) {
        val current = _state.value
        val profileId = current.profileId
        if (profileId.isEmpty()) return
        val existing = selector(current)
        if (!force && existing.loadedKey == key && (existing.data != null || existing.isLoading)) return
        jobs.remove(slot)?.cancel()
        jobs[slot] = viewModelScope.launch {
            _state.update { s ->
                updater(s, selector(s).copy(isLoading = true, error = null, loadedKey = key))
            }
            loader(profileId)
                .onSuccess { out ->
                    _state.update { s ->
                        updater(s, AsyncResourceState(data = out, isLoading = false, error = null, loadedKey = key))
                    }
                }
                .onFailure { err ->
                    _state.update { s ->
                        updater(
                            s,
                            selector(s).copy(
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
