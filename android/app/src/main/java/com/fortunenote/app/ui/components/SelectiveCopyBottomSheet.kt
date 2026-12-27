package com.fortunenote.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.*
import com.fortunenote.app.ui.theme.AstroTheme
import kotlinx.coroutines.launch

data class SelectiveCopyPayload(
    val profile: ProfileDto,
    val profileRepository: ProfileDataSource,
    val houseSystem: WesternHouseSystemDto? = null,
    val saju: SajuChartData? = null,
    val western: WesternChartData? = null,
    val predictive: PredictiveSuiteData? = null,
    val vedic: VedicChartData? = null
)

data class SelectiveCopyOptions(
    val incMeta: Boolean = true,
    val incSajuPillars: Boolean = true,
    val incSajuDaeun: Boolean = true,
    val incWesternPlanets: Boolean = true,
    val incWesternAspects: Boolean = true,
    val incWesternDignities: Boolean = true,
    val incWesternMoon: Boolean = true,
    val incWesternHours: Boolean = true,
    val incWesternDynamicAspects: Boolean = true,
    val incWesternReceptions: Boolean = true,
    val incWesternStars: Boolean = true,
    val incWesternParts: Boolean = true,
    val incWesternProfection: Boolean = true,
    val incWesternReturns: Boolean = true,
    val incWesternProgressions: Boolean = true,
    val incWesternTransitsDirections: Boolean = true,
    val incVedicRasi: Boolean = true,
    val incVedicIndicators: Boolean = true,
    val incVedicVargas: Boolean = true,
    val incVedicDasha: Boolean = true
) {
    companion object {
        fun allSelected() = SelectiveCopyOptions()
        fun basicOnly() = SelectiveCopyOptions(
            incMeta = true,
            incSajuPillars = true,
            incSajuDaeun = false,
            incWesternPlanets = true,
            incWesternAspects = true,
            incWesternDignities = false,
            incWesternMoon = false,
            incWesternHours = false,
            incWesternDynamicAspects = false,
            incWesternReceptions = false,
            incWesternStars = false,
            incWesternParts = false,
            incWesternProfection = false,
            incWesternReturns = false,
            incWesternProgressions = false,
            incWesternTransitsDirections = false,
            incVedicRasi = true,
            incVedicIndicators = false,
            incVedicVargas = false,
            incVedicDasha = false
        )
    }
}

private suspend fun exportSelectiveMarkdownFromRust(
    payload: SelectiveCopyPayload,
    selectedDomainTab: Int,
    options: SelectiveCopyOptions
): Result<String> = when (selectedDomainTab) {
    0 -> payload.profileRepository.exportSajuMarkdownSelective(
        id = payload.profile.id,
        options = SajuMarkdownOptionsDto(
            includeMeta = options.incMeta,
            includePillars = options.incSajuPillars,
            includeDaeun = options.incSajuDaeun
        )
    )
    1 -> {
        val targetDate = payload.predictive?.let {
            CalendarDateDto(year = it.targetYear, month = it.targetMonth, day = it.targetDay)
        }
        payload.profileRepository.exportWesternMarkdownSelective(
            id = payload.profile.id,
            houseSystem = payload.houseSystem,
            targetDate = targetDate,
            options = WesternMarkdownOptionsDto(
                includeMeta = options.incMeta,
                includePlanets = options.incWesternPlanets,
                includeAspects = options.incWesternAspects,
                includeDignities = options.incWesternDignities,
                includeMoon = options.incWesternMoon,
                includeHours = options.incWesternHours,
                includeDynamicAspects = options.incWesternDynamicAspects,
                includeReceptions = options.incWesternReceptions,
                includeStars = options.incWesternStars,
                includeParts = options.incWesternParts,
                includeProfection = options.incWesternProfection && targetDate != null,
                includeReturns = options.incWesternReturns && targetDate != null,
                includeProgressions = options.incWesternProgressions && targetDate != null,
                includeTransitsDirections = options.incWesternTransitsDirections && targetDate != null
            )
        )
    }
    else -> payload.profileRepository.exportVedicMarkdownSelective(
        id = payload.profile.id,
        options = VedicMarkdownOptionsDto(
            includeMeta = options.incMeta,
            includeRasi = options.incVedicRasi,
            includeIndicators = options.incVedicIndicators,
            includeVargas = options.incVedicVargas,
            includeDasha = options.incVedicDasha
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectiveCopyBottomSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    payload: SelectiveCopyPayload,
    selectedDomainTab: Int,
    isPredictiveLoading: Boolean = false
) {
    val isReady = when (selectedDomainTab) {
        0 -> payload.saju != null
        1 -> payload.western != null
        else -> payload.vedic != null
    }
    if (!isOpen || !isReady) return

    val context = LocalContext.current
    val colors = AstroTheme.colors
    val scope = rememberCoroutineScope()
    var options by remember { mutableStateOf(SelectiveCopyOptions.allSelected()) }
    var isExporting by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(stringResource(R.string.copy_sheet_title), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(stringResource(R.string.copy_sheet_subtitle), fontSize = 13.sp, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { options = SelectiveCopyOptions.allSelected() }) {
                    Text(stringResource(R.string.copy_select_all), color = colors.celestialBlue, fontSize = 13.sp)
                }
                TextButton(onClick = { options = SelectiveCopyOptions.basicOnly() }) {
                    Text(stringResource(R.string.copy_select_basic), color = colors.textSecondary, fontSize = 13.sp)
                }
            }

            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                CopyCheckboxItem(stringResource(R.string.copy_item_meta), options.incMeta) { options = options.copy(incMeta = it) }
                DomainCopyCheckboxes(
                    selectedDomainTab = selectedDomainTab,
                    payload = payload,
                    options = options,
                    isPredictiveLoading = isPredictiveLoading,
                    onChange = { options = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                enabled = !isExporting,
                onClick = {
                    scope.launch {
                        isExporting = true
                        exportSelectiveMarkdownFromRust(payload, selectedDomainTab, options)
                            .onSuccess { markdown ->
                                context.copyTextToClipboard(
                                    label = "Fortune Note Data",
                                    text = markdown,
                                    toastMessage = context.getString(R.string.copy_toast_success)
                                )
                                onDismiss()
                            }
                            .onFailure { err ->
                                Toast.makeText(context, err.message ?: context.getString(R.string.copy_toast_failed), Toast.LENGTH_LONG).show()
                            }
                        isExporting = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary)
            ) {
                Text(stringResource(R.string.copy_btn_execute), color = colors.background, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun DomainCopyCheckboxes(
    selectedDomainTab: Int,
    payload: SelectiveCopyPayload,
    options: SelectiveCopyOptions,
    isPredictiveLoading: Boolean,
    onChange: (SelectiveCopyOptions) -> Unit
) {
    when (selectedDomainTab) {
        0 -> {
            CopyCheckboxItem(stringResource(R.string.copy_saju_pillars), options.incSajuPillars) { onChange(options.copy(incSajuPillars = it)) }
            CopyCheckboxItem(stringResource(R.string.copy_saju_daeun), options.incSajuDaeun) { onChange(options.copy(incSajuDaeun = it)) }
        }
        1 -> WesternCopyCheckboxes(payload, options, isPredictiveLoading, onChange)
        else -> {
            CopyCheckboxItem(stringResource(R.string.copy_vedic_rasi), options.incVedicRasi) { onChange(options.copy(incVedicRasi = it)) }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_indicators), options.incVedicIndicators) { onChange(options.copy(incVedicIndicators = it)) }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_vargas), options.incVedicVargas) { onChange(options.copy(incVedicVargas = it)) }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_dasha), options.incVedicDasha) { onChange(options.copy(incVedicDasha = it)) }
        }
    }
}

@Composable
private fun WesternCopyCheckboxes(
    payload: SelectiveCopyPayload,
    options: SelectiveCopyOptions,
    isPredictiveLoading: Boolean,
    onChange: (SelectiveCopyOptions) -> Unit
) {
    val isWholeSign = isWholeSignHouseSystem(payload.western, payload.houseSystem)
    if (isWholeSign) {
        CopyCheckboxItem(stringResource(R.string.copy_west_ws_planets), options.incWesternPlanets) { onChange(options.copy(incWesternPlanets = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_aspects), options.incWesternAspects) { onChange(options.copy(incWesternAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_dignities), options.incWesternDignities) { onChange(options.copy(incWesternDignities = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_aspects), options.incWesternDynamicAspects) { onChange(options.copy(incWesternDynamicAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_parts), options.incWesternParts) { onChange(options.copy(incWesternParts = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_stars), options.incWesternStars) { onChange(options.copy(incWesternStars = it)) }
    } else {
        CopyCheckboxItem(stringResource(R.string.copy_west_regio_planets), options.incWesternPlanets) { onChange(options.copy(incWesternPlanets = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_aspects), options.incWesternAspects) { onChange(options.copy(incWesternAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_dignities), options.incWesternDignities) { onChange(options.copy(incWesternDignities = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_moon), options.incWesternMoon) { onChange(options.copy(incWesternMoon = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hours), options.incWesternHours) { onChange(options.copy(incWesternHours = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_aspects), options.incWesternDynamicAspects) { onChange(options.copy(incWesternDynamicAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_receptions), options.incWesternReceptions) { onChange(options.copy(incWesternReceptions = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_stars), options.incWesternStars) { onChange(options.copy(incWesternStars = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_parts), options.incWesternParts) { onChange(options.copy(incWesternParts = it)) }
    }
    val colors = AstroTheme.colors
    val pred = payload.predictive
    if (pred != null) {
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = colors.border, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(6.dp))
        CopyCheckboxItem(stringResource(R.string.copy_west_profection_fmt, pred.targetYear), options.incWesternProfection) { onChange(options.copy(incWesternProfection = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_returns_fmt, pred.targetYear), options.incWesternReturns) { onChange(options.copy(incWesternReturns = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_progressions), options.incWesternProgressions) { onChange(options.copy(incWesternProgressions = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_transits_directions), options.incWesternTransitsDirections) { onChange(options.copy(incWesternTransitsDirections = it)) }
    } else if (isPredictiveLoading) {
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = colors.border, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.celestialBlue)
            Text(stringResource(R.string.copy_predictive_loading), color = colors.textSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun CopyCheckboxItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AstroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = colors.accentPrimary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, color = colors.textPrimary, fontSize = 14.sp)
    }
}
