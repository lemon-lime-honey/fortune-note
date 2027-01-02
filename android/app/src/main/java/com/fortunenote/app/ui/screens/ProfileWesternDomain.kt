package com.fortunenote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.TraditionalAspectData
import com.fortunenote.app.data.WesternAspectData
import com.fortunenote.app.data.WesternCalculationOutputDto
import com.fortunenote.app.data.WesternChartData
import com.fortunenote.app.data.WesternHouseSystemDto
import com.fortunenote.app.data.isWholeSignHouseSystem
import com.fortunenote.app.ui.WesternSubTab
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
import com.fortunenote.app.ui.components.aspectShortCode
import com.fortunenote.app.ui.components.bodyCode
import com.fortunenote.app.ui.components.formatLongitudeSignDeg
import com.fortunenote.app.ui.components.formatOrb
import com.fortunenote.app.ui.components.formatSignAndDeg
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
            val isSelected = selectedHouse == hSys
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSelected) colors.accentPrimary else colors.surface)
                    .border(1.dp, if (isSelected) colors.accentPrimary else colors.border, RoundedCornerShape(4.dp))
                    .clickable { onSelectHouse(hSys) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) colors.background else colors.textSecondary,
                    style = TabularMonoStyle
                )
            }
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

private fun formatWesternPlacementsCopyText(w: WesternChartData): String = buildString {
    appendLine("ASC: ${formatLongitudeSignDeg(w.ascendant)} | MC: ${formatLongitudeSignDeg(w.midheaven)}")
    w.planets.forEach { p ->
        appendLine("${bodyCode(p.name)}: ${formatSignAndDeg(p.signIndex, p.signDegree)} (H${p.houseNumber}) ${if (p.isRetrograde) "Rx" else ""}")
    }
    w.nodes.forEach { n ->
        appendLine("${bodyCode(n.name)}: ${formatSignAndDeg(n.signIndex, n.signDegree)} (H${n.houseNumber})")
    }
}.trimEnd()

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
            SectionCopyButton("Western Aspects") {
                if (tradAspects.isNotEmpty()) {
                    tradAspects.joinToString("\n") { a ->
                        val motionTag = (if (a.isApplying) "APP" else "SEP") + if (a.isPartile) "·PRT" else ""
                        "${bodyCode(a.planet1)} ${aspectShortCode(a.aspectType)} ${bodyCode(a.planet2)} (Orb ${formatOrb(a.orb)}, $motionTag)"
                    }
                } else {
                    w.aspects.joinToString("\n") { a ->
                        "${bodyCode(a.planet1)} ${aspectShortCode(a.aspectType)} ${bodyCode(a.planet2)} (Orb ${formatOrb(a.orb)})"
                    }
                }
            }
        }
    ) {
        when {
            tradAspects.isNotEmpty() -> TraditionalAspectsTable(tradAspects)
            w.aspects.isNotEmpty() -> StandardAspectsTable(w.aspects)
            else -> Box(modifier = Modifier.padding(12.dp)) {
                Text("No major aspects within orb.", fontSize = 12.sp, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun TraditionalAspectsTable(aspects: List<TraditionalAspectData>) {
    val colors = AstroTheme.colors
    val cols = listOf(
        TableColSpec("BODY A", 0.9f, TextAlign.Start, monospace = true),
        TableColSpec("ASPECT", 1.1f, TextAlign.Center, monospace = true),
        TableColSpec("BODY B", 0.9f, TextAlign.Center, monospace = true),
        TableColSpec("ORB", 0.85f, TextAlign.End, monospace = true),
        TableColSpec("MOTION", 0.95f, TextAlign.End, monospace = true)
    )
    AstroTableHeader(cols)
    aspects.forEachIndexed { idx, a ->
        val motionTag = (if (a.isApplying) "APP" else "SEP") + if (a.isPartile) "·PRT" else ""
        AstroTableRow(
            columns = cols,
            striped = idx % 2 == 1,
            cells = listOf(
                TableCellData(bodyCode(a.planet1), colors.textPrimary, FontWeight.Bold),
                TableCellData(aspectCode(a.aspectType), aspectSemanticColor(a.aspectType, colors), FontWeight.Bold),
                TableCellData(bodyCode(a.planet2), colors.textPrimary, FontWeight.Bold),
                TableCellData(formatOrb(a.orb), colors.textPrimary),
                TableCellData(motionTag, if (a.isApplying) colors.celestialBlue else colors.textSecondary, badgeColor = if (a.isPartile) colors.celestialBlue else null)
            )
        )
    }
}

@Composable
private fun StandardAspectsTable(aspects: List<WesternAspectData>) {
    val colors = AstroTheme.colors
    val cols = listOf(
        TableColSpec("BODY A", 1.0f, TextAlign.Start, monospace = true),
        TableColSpec("ASPECT", 1.2f, TextAlign.Center, monospace = true),
        TableColSpec("BODY B", 1.0f, TextAlign.Center, monospace = true),
        TableColSpec("ORB", 1.0f, TextAlign.End, monospace = true)
    )
    AstroTableHeader(cols)
    aspects.forEachIndexed { idx, a ->
        AstroTableRow(
            columns = cols,
            striped = idx % 2 == 1,
            cells = listOf(
                TableCellData(bodyCode(a.planet1), colors.textPrimary, FontWeight.Bold),
                TableCellData(aspectCode(a.aspectType), aspectSemanticColor(a.aspectType, colors), FontWeight.Bold),
                TableCellData(bodyCode(a.planet2), colors.textPrimary, FontWeight.Bold),
                TableCellData(formatOrb(a.orb), colors.textPrimary)
            )
        )
    }
}
