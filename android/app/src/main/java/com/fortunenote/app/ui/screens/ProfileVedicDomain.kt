package com.fortunenote.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.data.BhinnaAshtakavargaRowData
import com.fortunenote.app.data.DashaPeriodData
import com.fortunenote.app.data.VARGA_DEFINITIONS
import com.fortunenote.app.data.VargaChartData
import com.fortunenote.app.data.VedicCalculationOutputDto
import com.fortunenote.app.data.VedicChartData
import com.fortunenote.app.data.VedicKarakaData
import com.fortunenote.app.ui.VedicSubTab
import com.fortunenote.app.ui.components.AstroEnumSubTabBar
import com.fortunenote.app.ui.components.AstroPanelCard
import com.fortunenote.app.ui.components.AstroStatusBadge
import com.fortunenote.app.ui.components.AstroTableDetailDrawer
import com.fortunenote.app.ui.components.AstroTableHeader
import com.fortunenote.app.ui.components.AstroTableRow
import com.fortunenote.app.ui.components.CompactMetricGrid
import com.fortunenote.app.ui.components.DomainErrorCard
import com.fortunenote.app.ui.components.LoadingStateBox
import com.fortunenote.app.ui.components.MetricTileItem
import com.fortunenote.app.ui.components.TableCellData
import com.fortunenote.app.ui.components.TableColSpec
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.components.VedicArudhaPadasCard
import com.fortunenote.app.ui.components.VedicChartDiamond
import com.fortunenote.app.ui.components.VedicDrishtiCard
import com.fortunenote.app.ui.components.VedicPanchangaCard
import com.fortunenote.app.ui.components.VedicPlacementsTableCard
import com.fortunenote.app.ui.components.formatDegMin
import com.fortunenote.app.ui.components.formatVedicLagnaSummary
import com.fortunenote.app.ui.components.signCode
import com.fortunenote.app.ui.components.vedicGrahaCode
import com.fortunenote.app.ui.components.vedicRasiCode
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

data class VedicDomainUiState(
    val vedicOutput: VedicCalculationOutputDto?,
    val isLoading: Boolean,
    val error: String?,
    val selectedVarga: String,
    val selectedSubTab: VedicSubTab,
    val expandedDashaKey: String?
)

@Composable
internal fun VedicDomainContent(
    state: VedicDomainUiState,
    onOpenVargaPicker: () -> Unit,
    onSelectSubTab: (VedicSubTab) -> Unit,
    onToggleDashaKey: (String) -> Unit,
    onRetry: () -> Unit
) {
    when {
        state.isLoading -> LoadingStateBox()
        state.error != null -> DomainErrorCard(message = state.error, onRetry = onRetry)
        state.vedicOutput != null -> VedicLoadedBody(
            v = state.vedicOutput.vedic,
            state = state,
            onOpenVargaPicker = onOpenVargaPicker,
            onSelectSubTab = onSelectSubTab,
            onToggleDashaKey = onToggleDashaKey
        )
    }
}

@Composable
private fun VedicLoadedBody(
    v: VedicChartData,
    state: VedicDomainUiState,
    onOpenVargaPicker: () -> Unit,
    onSelectSubTab: (VedicSubTab) -> Unit,
    onToggleDashaKey: (String) -> Unit
) {
    val activeVargaChart = v.vargas[state.selectedVarga]
    val vargaTitle = VARGA_DEFINITIONS.find { it.code == state.selectedVarga }?.let { "${it.code} · ${it.name}" } ?: state.selectedVarga

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VargaHeaderButton(vargaTitle = vargaTitle, onClick = onOpenVargaPicker)
        VedicChartDiamond(data = v, selectedVarga = activeVargaChart)
        AstroEnumSubTabBar(
            entries = VedicSubTab.entries,
            selected = state.selectedSubTab,
            labelOf = { it.label },
            onSelect = onSelectSubTab
        )
        when (state.selectedSubTab) {
            VedicSubTab.PLACEMENTS -> VedicPlacementsTab(v, state.selectedVarga, activeVargaChart)
            VedicSubTab.PANCHANGA_KARAKAS -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VedicPanchangaCard(v.panchanga, title = "Natal Panchanga")
                VedicCharaKarakasCard(v.charaKarakas)
            }
            VedicSubTab.PADAS_DRISHTI -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VedicArudhaPadasCard(v.arudhaPadas, title = "Arudha Padas (AL ~ UL)")
                VedicDrishtiCard(v.drishti, title = "Graha Drishti (Parashari Full & Special Aspects)", targetColumnHeader = "TARGET BHAVA")
            }
            VedicSubTab.ASHTAKAVARGA -> VedicAshtakavargaSubSection(v)
            VedicSubTab.DASHA -> VedicDashaSubSection(v, state.expandedDashaKey, onToggleDashaKey)
        }
    }
}

@Composable
private fun VargaHeaderButton(vargaTitle: String, onClick: () -> Unit) {
    val colors = AstroTheme.colors
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ACTIVE DIVISIONAL CHART", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary, style = TabularMonoStyle)
                Text(vargaTitle.uppercase(Locale.US), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, style = TabularMonoStyle)
            }
            Surface(shape = RoundedCornerShape(4.dp), color = colors.accentPrimary) {
                Text("SELECT VARGA (19)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.background, style = TabularMonoStyle, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
        }
    }
}

@Composable
private fun VedicPlacementsTab(
    v: VedicChartData,
    selectedVarga: String,
    activeVargaChart: VargaChartData?
) {
    val colors = AstroTheme.colors
    val ayanamshaInfo = if (v.ayanamshaDeg > 0.0) {
        " · ${v.ayanamshaName} ${String.format(Locale.US, "%.2f°", v.ayanamshaDeg)}"
    } else ""
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VedicPlacementsTableCard(
            v = v,
            title = "Sidereal Graha Placements (D1 Rasi)",
            subtitle = "Lagna: ${formatVedicLagnaSummary(v.lagnaSign, v.lagnaSidereal)}$ayanamshaInfo"
        )
        if (selectedVarga != "D1" && activeVargaChart != null) {
            AstroPanelCard(
                title = "$selectedVarga Divisional Placements",
                subtitle = "$selectedVarga Lagna: ${vedicRasiCode(activeVargaChart.lagnaSign)}",
                contentPadding = PaddingValues(0.dp)
            ) {
                val cols = listOf(
                    TableColSpec("GRAHA", 1.1f, TextAlign.Start, monospace = true),
                    TableColSpec("DIVISIONAL RASI", 1.9f, TextAlign.Start, monospace = true),
                    TableColSpec("BHAVA", 0.9f, TextAlign.End, monospace = true)
                )
                AstroTableHeader(cols)
                activeVargaChart.placements.forEachIndexed { idx, vp ->
                    AstroTableRow(
                        columns = cols,
                        striped = idx % 2 == 1,
                        cells = listOf(
                            TableCellData(vedicGrahaCode(vp.planetName), colors.textPrimary, FontWeight.Bold),
                            TableCellData(vedicRasiCode(vp.signIndex), colors.textPrimary),
                            TableCellData("H${vp.house}", colors.celestialBlue, FontWeight.Bold)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun VedicCharaKarakasCard(karakas: List<VedicKarakaData>) {
    if (karakas.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = "Jaimini Chara Karakas (7-Karaka Scheme)", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("KARAKA", 1.8f, TextAlign.Start),
            TableColSpec("GRAHA", 0.9f, TextAlign.Center, monospace = true),
            TableColSpec("EFF. DEGREE", 1.1f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        karakas.forEachIndexed { idx, ck ->
            val isAk = ck.karaka.startsWith("Atmakaraka", ignoreCase = true)
            val col = if (isAk) colors.celestialBlue else colors.textPrimary
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(ck.karaka, col, FontWeight.Bold),
                    TableCellData(vedicGrahaCode(ck.planet), col, FontWeight.Bold),
                    TableCellData(formatDegMin(ck.effectiveDegree), colors.textSecondary)
                )
            )
        }
    }
}

@Composable
private fun VedicAshtakavargaSubSection(v: VedicChartData) {
    val colors = AstroTheme.colors
    val av = v.ashtakavarga
    if (av.totalBindus == 0) {
        AstroPanelCard(title = "Ashtakavarga") {
            Text("Ashtakavarga data unavailable.", fontSize = 12.sp, color = colors.textSecondary)
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroPanelCard(
            title = "Sarvashtakavarga (SAV)",
            headerAction = { AstroStatusBadge("TOTAL ${av.totalBindus}", colors.celestialBlue) }
        ) {
            val tiles = av.sarva.mapIndexed { sIdx, pts ->
                val bhava = ((sIdx - v.lagnaSign + 12) % 12) + 1
                val highlight = when {
                    pts >= 30 -> colors.celestialBlue
                    pts < 25 -> colors.crimsonAlert
                    else -> null
                }
                MetricTileItem(signCode(sIdx), "$pts PTS", "H$bhava", highlight)
            }
            CompactMetricGrid(items = tiles, columns = 4)
        }
        if (av.bhinna.isNotEmpty()) {
            BhinnaAshtakavargaCard(av.bhinna)
        }
    }
}

@Composable
private fun BhinnaAshtakavargaCard(bhinna: List<BhinnaAshtakavargaRowData>) {
    val colors = AstroTheme.colors
    AstroPanelCard(title = "Bhinna Ashtakavarga (BAV)", contentPadding = PaddingValues(0.dp)) {
        val cols = buildList {
            add(TableColSpec("GRAHA", 1.1f, TextAlign.Start, monospace = true))
            for (i in 1..12) add(TableColSpec("$i", 0.55f, TextAlign.Center, monospace = true))
            add(TableColSpec("TOT", 0.85f, TextAlign.End, monospace = true))
        }
        AstroTableHeader(cols)
        bhinna.forEachIndexed { idx, row ->
            val cells = buildList {
                add(TableCellData(vedicGrahaCode(row.planet), colors.textPrimary, FontWeight.Bold))
                for (i in 0 until 12) {
                    val b = row.bindus.getOrElse(i) { 0 }
                    val col = when {
                        b >= 5 -> colors.celestialBlue
                        b <= 2 -> colors.crimsonAlert
                        else -> colors.textSecondary
                    }
                    add(TableCellData("$b", col, if (b >= 5) FontWeight.Bold else FontWeight.Normal))
                }
                add(TableCellData("${row.total}", colors.textPrimary, FontWeight.Bold))
            }
            AstroTableRow(columns = cols, striped = idx % 2 == 1, cells = cells)
        }
    }
}

@Composable
private fun VedicDashaSubSection(
    v: VedicChartData,
    expandedDashaKey: String?,
    onToggleDashaKey: (String) -> Unit
) {
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = "Vimshottari Dasha Sequence",
        subtitle = "Tap any Mahadasha row to expand Antardasha sub-periods",
        contentPadding = PaddingValues(0.dp)
    ) {
        val cols = listOf(
            TableColSpec("MAHADASHA", 1.2f, TextAlign.Start, monospace = true),
            TableColSpec("START DATE", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("END DATE", 1.3f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        v.vimshottariDashas.forEachIndexed { idx, d ->
            val rowKey = "${idx}_${d.lord}"
            val isExpanded = expandedDashaKey == rowKey
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                onClick = { onToggleDashaKey(rowKey) },
                cells = listOf(
                    TableCellData("${vedicGrahaCode(d.lord)} · ${d.lord}", if (isExpanded) colors.celestialBlue else colors.textPrimary, FontWeight.Bold),
                    TableCellData(d.startDateFormatted, colors.textSecondary),
                    TableCellData(d.endDateFormatted, colors.textPrimary, FontWeight.SemiBold)
                )
            )
            if (isExpanded && d.subPeriods.isNotEmpty()) {
                AntardashaSubList(d)
            }
        }
    }
}

@Composable
private fun AntardashaSubList(d: DashaPeriodData) {
    val colors = AstroTheme.colors
    AstroTableDetailDrawer(
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalSpacing = 0.dp
    ) {
        d.subPeriods.forEach { sub ->
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${vedicGrahaCode(d.lord)}-${vedicGrahaCode(sub.lord)} (${sub.lord})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, style = TabularMonoStyle)
                Text("${sub.startDateFormatted} ~ ${sub.endDateFormatted}", fontSize = 11.sp, color = colors.textSecondary, style = TabularMonoStyle)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VargaPickerModalSheet(
    selectedVarga: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AstroTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SELECT DIVISIONAL CHART (19 VARGAS)", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = colors.textPrimary, style = TabularMonoStyle)
            VARGA_DEFINITIONS.chunked(3).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until 3) {
                        val item = rowItems.getOrNull(i)
                        if (item != null) {
                            VargaTileButton(item.code, item.name, item.code == selectedVarga, { onSelect(item.code) }, Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VargaTileButton(
    code: String,
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = AstroTheme.colors
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) colors.accentPrimary else colors.surface)
            .border(1.dp, if (isSelected) colors.accentPrimary else colors.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(code, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isSelected) colors.background else colors.celestialBlue, style = TabularMonoStyle, maxLines = 1)
        Text(name, fontSize = 10.sp, color = if (isSelected) colors.background.copy(alpha = 0.85f) else colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
