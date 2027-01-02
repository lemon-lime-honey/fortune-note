package com.fortunenote.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.WesternCalculationOutputDto
import com.fortunenote.app.data.WesternChartData
import com.fortunenote.app.data.WesternHouseSystemDto
import com.fortunenote.app.data.isWholeSignHouseSystem
import com.fortunenote.app.ui.WesternSubTab
import com.fortunenote.app.ui.components.AstroActionChip
import com.fortunenote.app.ui.components.AstroEnumSubTabBar
import com.fortunenote.app.ui.components.AstroPanelCard
import com.fortunenote.app.ui.components.AstroTableHeader
import com.fortunenote.app.ui.components.AstroTableRow
import com.fortunenote.app.ui.components.CompactMetricGrid
import com.fortunenote.app.ui.components.DomainErrorCard
import com.fortunenote.app.ui.components.LoadingStateBox
import com.fortunenote.app.ui.components.MetricTileItem
import com.fortunenote.app.ui.components.PredictiveControlState
import com.fortunenote.app.ui.components.SectionCopyButton
import com.fortunenote.app.ui.components.TableCellData
import com.fortunenote.app.ui.components.TableColSpec
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.components.WesternAnglesGrid
import com.fortunenote.app.ui.components.WesternChartWheel
import com.fortunenote.app.ui.components.WesternPredictiveSection
import com.fortunenote.app.ui.components.WesternTraditionalSection
import com.fortunenote.app.ui.components.aspectCode
import com.fortunenote.app.ui.components.aspectSemanticColor
import com.fortunenote.app.ui.components.bodyCode
import com.fortunenote.app.ui.components.formatAspectMotionTag
import com.fortunenote.app.ui.components.formatLongitudeSignDeg
import com.fortunenote.app.ui.components.formatOrb
import com.fortunenote.app.ui.components.formatSignAndDeg
import com.fortunenote.app.ui.components.formatWesternAspectsCopyText
import com.fortunenote.app.ui.components.formatWesternPlacementsCopyText
import com.fortunenote.app.ui.components.retrogradeStateCell
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

data class WesternDomainUiState(
    val westernOutput: WesternCalculationOutputDto?,
    val isLoading: Boolean,
    val error: String?,
    val selectedHouse: WesternHouseSystemDto,
    val selectedSubTab: WesternSubTab,
    val predictiveData: PredictiveSuiteData?,
    val predictiveControl: PredictiveControlState
)

@Composable
internal fun WesternDomainContent(
    profile: ProfileDto,
    state: WesternDomainUiState,
    onSelectHouse: (WesternHouseSystemDto) -> Unit,
    onSelectSubTab: (WesternSubTab) -> Unit,
    onRetry: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TraditionSelectorBar(selectedHouse = state.selectedHouse, onSelectHouse = onSelectHouse)
        when {
            state.isLoading -> LoadingStateBox()
            state.error != null -> DomainErrorCard(message = state.error, onRetry = onRetry)
            state.westernOutput != null -> WesternLoadedBody(
                profile = profile,
                w = state.westernOutput.western,
                state = state,
                onSelectSubTab = onSelectSubTab
            )
        }
    }
}

@Composable
private fun TraditionSelectorBar(
    selectedHouse: WesternHouseSystemDto,
    onSelectHouse: (WesternHouseSystemDto) -> Unit
) {
    val colors = AstroTheme.colors
    val traditionSystems = listOf(
        WesternHouseSystemDto.WHOLE_SIGN to stringResource(R.string.tradition_whole_sign_label),
        WesternHouseSystemDto.REGIOMONTANUS to stringResource(R.string.tradition_regiomontanus_label)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "TRADITION",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
            style = TabularMonoStyle,
            modifier = Modifier.padding(end = 4.dp)
        )
        traditionSystems.forEach { (hSys, label) ->
            AstroActionChip(
                label = label,
                selected = selectedHouse == hSys,
                onClick = { onSelectHouse(hSys) }
            )
        }
    }
}

@Composable
private fun WesternLoadedBody(
    profile: ProfileDto,
    w: WesternChartData,
    state: WesternDomainUiState,
    onSelectSubTab: (WesternSubTab) -> Unit
) {
    val isWholeSign = isWholeSignHouseSystem(w, state.selectedHouse)
    val mcHouseTag = if (isWholeSign && w.hellenistic != null) "H${w.hellenistic!!.angles.midheavenHouse}" else "H10"
    WesternChartWheel(data = w)
    WesternAnglesGrid(ascendant = w.ascendant, midheaven = w.midheaven, mcHouseTag = mcHouseTag)
    AstroEnumSubTabBar(
        entries = WesternSubTab.entries,
        selected = state.selectedSubTab,
        labelOf = { it.label(isWholeSign) },
        onSelect = onSelectSubTab
    )
    when (state.selectedSubTab) {
        WesternSubTab.PLACEMENTS -> WesternPlacementsSubSection(w)
        WesternSubTab.ASPECTS -> WesternAspectsSubSection(w)
        WesternSubTab.TRADITIONAL -> WesternTraditionalTabBody(w, isWholeSign)
        WesternSubTab.PREDICTIVE -> WesternPredictiveSection(
            profile = profile,
            predictiveData = state.predictiveData,
            control = state.predictiveControl
        )
    }
}

@Composable
private fun WesternTraditionalTabBody(w: WesternChartData, isWholeSign: Boolean) {
    val colors = AstroTheme.colors
    val activeTrad = if (isWholeSign) null else w.traditional
    val activeHell = if (isWholeSign) w.hellenistic else null
    if (activeTrad != null || activeHell != null) {
        WesternTraditionalSection(data = activeTrad, hellenistic = activeHell, isHorary = false)
    } else {
        AstroPanelCard(title = if (isWholeSign) "Hellenistic Analysis" else "Medieval Analysis") {
            Text("Analysis data unavailable.", fontSize = 12.sp, color = colors.textSecondary)
        }
    }
}

@Composable
fun WesternPlacementsSubSection(w: WesternChartData) {
    val colors = AstroTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroPanelCard(
            title = "Planetary & Nodal Placements",
            contentPadding = PaddingValues(0.dp),
            headerAction = {
                SectionCopyButton("Western Placements") { formatWesternPlacementsCopyText(w) }
            }
        ) {
            val cols = listOf(
                TableColSpec("BODY", 0.85f, TextAlign.Start, monospace = true),
                TableColSpec("SIGN & DEG", 1.35f, TextAlign.Start, monospace = true),
                TableColSpec("HOUSE", 0.7f, TextAlign.Center, monospace = true),
                TableColSpec("SPEED", 1.0f, TextAlign.End, monospace = true),
                TableColSpec("STATE", 0.75f, TextAlign.End, monospace = true)
            )
            AstroTableHeader(cols)
            w.planets.forEachIndexed { idx, p ->
                AstroTableRow(
                    columns = cols,
                    striped = idx % 2 == 1,
                    cells = listOf(
                        TableCellData(bodyCode(p.name), colors.textPrimary, FontWeight.Bold),
                        TableCellData(formatSignAndDeg(p.signIndex, p.signDegree), colors.textPrimary),
                        TableCellData("H${p.houseNumber}", colors.textSecondary),
                        TableCellData(String.format(Locale.US, "%+.2f°", p.speed), colors.textSecondary),
                        retrogradeStateCell(p.isRetrograde, colors)
                    )
                )
            }
            w.nodes.forEachIndexed { idx, n ->
                AstroTableRow(
                    columns = cols,
                    striped = (w.planets.size + idx) % 2 == 1,
                    cells = listOf(
                        TableCellData(bodyCode(n.name), colors.celestialBlue, FontWeight.Bold),
                        TableCellData(formatSignAndDeg(n.signIndex, n.signDegree), colors.textPrimary),
                        TableCellData("H${n.houseNumber}", colors.textSecondary),
                        TableCellData("-", colors.textSecondary),
                        TableCellData("NODE", colors.textSecondary)
                    )
                )
            }
        }
        WesternHouseCuspsCard(w)
    }
}

@Composable
private fun WesternHouseCuspsCard(w: WesternChartData) {
    if (w.houseCusps.size != 12) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = "12 House Cusps (${w.houseSystemLabel})") {
        val tiles = w.houseCusps.mapIndexed { idx, cuspLon ->
            val hNum = idx + 1
            val ruler = w.houseCuspRulers.getOrElse(idx) { "" }
            val highlight = when (hNum) {
                1 -> colors.crimsonAlert
                10 -> colors.celestialBlue
                4, 7 -> colors.textPrimary
                else -> null
            }
            MetricTileItem("H$hNum", formatLongitudeSignDeg(cuspLon), bodyCode(ruler), highlight)
        }
        CompactMetricGrid(items = tiles, columns = 3)
    }
}

@Composable
fun WesternAspectsSubSection(w: WesternChartData) {
    val colors = AstroTheme.colors
    val isWholeSign = isWholeSignHouseSystem(w)
    val tradAspects = if (isWholeSign) w.hellenistic?.aspects.orEmpty() else w.traditional?.traditionalAspects.orEmpty()

    AstroPanelCard(
        title = "Planetary Aspects",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Western Aspects") { formatWesternAspectsCopyText(w, tradAspects) }
        }
    ) {
        when {
            tradAspects.isNotEmpty() -> WesternAspectsTable(
                showMotion = true,
                rows = tradAspects.map { a ->
                    WesternAspectRowModel(
                        planet1 = a.planet1,
                        aspectType = a.aspectType,
                        planet2 = a.planet2,
                        orb = a.orb,
                        motionTag = formatAspectMotionTag(a.isApplying, a.isPartile),
                        isApplying = a.isApplying,
                        isPartile = a.isPartile
                    )
                }
            )
            w.aspects.isNotEmpty() -> WesternAspectsTable(
                showMotion = false,
                rows = w.aspects.map { a ->
                    WesternAspectRowModel(
                        planet1 = a.planet1,
                        aspectType = a.aspectType,
                        planet2 = a.planet2,
                        orb = a.orb
                    )
                }
            )
            else -> Box(modifier = Modifier.padding(12.dp)) {
                Text("No major aspects within orb.", fontSize = 12.sp, color = colors.textSecondary)
            }
        }
    }
}

private data class WesternAspectRowModel(
    val planet1: String,
    val aspectType: String,
    val planet2: String,
    val orb: Double,
    val motionTag: String? = null,
    val isApplying: Boolean = false,
    val isPartile: Boolean = false
)

@Composable
private fun WesternAspectsTable(
    rows: List<WesternAspectRowModel>,
    showMotion: Boolean
) {
    val colors = AstroTheme.colors
    val cols = buildList {
        add(TableColSpec("BODY A", if (showMotion) 0.9f else 1.0f, TextAlign.Start, monospace = true))
        add(TableColSpec("ASPECT", if (showMotion) 1.1f else 1.2f, TextAlign.Center, monospace = true))
        add(TableColSpec("BODY B", if (showMotion) 0.9f else 1.0f, TextAlign.Center, monospace = true))
        add(TableColSpec("ORB", if (showMotion) 0.85f else 1.0f, TextAlign.End, monospace = true))
        if (showMotion) {
            add(TableColSpec("MOTION", 0.95f, TextAlign.End, monospace = true))
        }
    }
    AstroTableHeader(cols)
    rows.forEachIndexed { idx, a ->
        val cells = buildList {
            add(TableCellData(bodyCode(a.planet1), colors.textPrimary, FontWeight.Bold))
            add(TableCellData(aspectCode(a.aspectType), aspectSemanticColor(a.aspectType, colors), FontWeight.Bold))
            add(TableCellData(bodyCode(a.planet2), colors.textPrimary, FontWeight.Bold))
            add(TableCellData(formatOrb(a.orb), colors.textPrimary))
            if (showMotion) {
                add(
                    TableCellData(
                        text = a.motionTag.orEmpty(),
                        color = if (a.isApplying) colors.celestialBlue else colors.textSecondary,
                        badgeColor = if (a.isPartile) colors.celestialBlue else null
                    )
                )
            }
        }
        AstroTableRow(columns = cols, striped = idx % 2 == 1, cells = cells)
    }
}
