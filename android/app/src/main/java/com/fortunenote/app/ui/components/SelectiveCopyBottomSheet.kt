package com.fortunenote.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.ui.DomainCopySelection
import com.fortunenote.app.ui.ProfileDomainTab
import com.fortunenote.app.ui.theme.AstroTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectiveCopyBottomSheet(
    isOpen: Boolean,
    domain: ProfileDomainTab,
    isDomainReady: Boolean,
    isWholeSignWestern: Boolean,
    predictiveTargetYear: Int?,
    isPredictiveLoading: Boolean = false,
    isExporting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmCopy: (DomainCopySelection) -> Unit
) {
    if (!isOpen || !isDomainReady) return

    val colors = AstroTheme.colors
    var selection by remember(domain) { mutableStateOf(DomainCopySelection.allSelected(domain)) }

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
                TextButton(onClick = { selection = DomainCopySelection.allSelected(domain) }) {
                    Text(stringResource(R.string.copy_select_all), color = colors.celestialBlue, fontSize = 13.sp)
                }
                TextButton(onClick = { selection = DomainCopySelection.basicOnly(domain) }) {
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
                CopyCheckboxItem(stringResource(R.string.copy_item_meta), selection.includeMeta) {
                    selection = selection.withIncludeMeta(it)
                }
                DomainCopyCheckboxes(
                    selection = selection,
                    isWholeSignWestern = isWholeSignWestern,
                    predictiveTargetYear = predictiveTargetYear,
                    isPredictiveLoading = isPredictiveLoading,
                    onChange = { selection = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                enabled = !isExporting,
                onClick = { onConfirmCopy(selection) },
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
    selection: DomainCopySelection,
    isWholeSignWestern: Boolean,
    predictiveTargetYear: Int?,
    isPredictiveLoading: Boolean,
    onChange: (DomainCopySelection) -> Unit
) {
    when (selection) {
        is DomainCopySelection.Saju -> {
            CopyCheckboxItem(stringResource(R.string.copy_saju_pillars), selection.includePillars) {
                onChange(selection.copy(includePillars = it))
            }
            CopyCheckboxItem(stringResource(R.string.copy_saju_daeun), selection.includeDaeun) {
                onChange(selection.copy(includeDaeun = it))
            }
        }
        is DomainCopySelection.Western -> WesternCopyCheckboxes(
            options = selection,
            isWholeSign = isWholeSignWestern,
            predictiveTargetYear = predictiveTargetYear,
            isPredictiveLoading = isPredictiveLoading,
            onChange = onChange
        )
        is DomainCopySelection.Vedic -> {
            CopyCheckboxItem(stringResource(R.string.copy_vedic_rasi), selection.includeRasi) {
                onChange(selection.copy(includeRasi = it))
            }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_indicators), selection.includeIndicators) {
                onChange(selection.copy(includeIndicators = it))
            }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_vargas), selection.includeVargas) {
                onChange(selection.copy(includeVargas = it))
            }
            CopyCheckboxItem(stringResource(R.string.copy_vedic_dasha), selection.includeDasha) {
                onChange(selection.copy(includeDasha = it))
            }
        }
    }
}

@Composable
private fun WesternCopyCheckboxes(
    options: DomainCopySelection.Western,
    isWholeSign: Boolean,
    predictiveTargetYear: Int?,
    isPredictiveLoading: Boolean,
    onChange: (DomainCopySelection.Western) -> Unit
) {
    if (isWholeSign) {
        CopyCheckboxItem(stringResource(R.string.copy_west_ws_planets), options.includePlanets) { onChange(options.copy(includePlanets = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_aspects), options.includeAspects) { onChange(options.copy(includeAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_dignities), options.includeDignities) { onChange(options.copy(includeDignities = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_aspects), options.includeDynamicAspects) { onChange(options.copy(includeDynamicAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hell_parts), options.includeParts) { onChange(options.copy(includeParts = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_stars), options.includeStars) { onChange(options.copy(includeStars = it)) }
    } else {
        CopyCheckboxItem(stringResource(R.string.copy_west_regio_planets), options.includePlanets) { onChange(options.copy(includePlanets = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_aspects), options.includeAspects) { onChange(options.copy(includeAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_dignities), options.includeDignities) { onChange(options.copy(includeDignities = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_moon), options.includeMoon) { onChange(options.copy(includeMoon = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_hours), options.includeHours) { onChange(options.copy(includeHours = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_aspects), options.includeDynamicAspects) { onChange(options.copy(includeDynamicAspects = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_receptions), options.includeReceptions) { onChange(options.copy(includeReceptions = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_stars), options.includeStars) { onChange(options.copy(includeStars = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_med_parts), options.includeParts) { onChange(options.copy(includeParts = it)) }
    }
    val colors = AstroTheme.colors
    if (predictiveTargetYear != null) {
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = colors.border, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(6.dp))
        CopyCheckboxItem(stringResource(R.string.copy_west_profection_fmt, predictiveTargetYear), options.includeProfection) { onChange(options.copy(includeProfection = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_returns_fmt, predictiveTargetYear), options.includeReturns) { onChange(options.copy(includeReturns = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_progressions), options.includeProgressions) { onChange(options.copy(includeProgressions = it)) }
        CopyCheckboxItem(stringResource(R.string.copy_west_transits_directions), options.includeTransitsDirections) { onChange(options.copy(includeTransitsDirections = it)) }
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
