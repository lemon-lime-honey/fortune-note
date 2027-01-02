package com.fortunenote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.ArabicPartData
import com.fortunenote.app.data.FixedStarConjunctionData
import com.fortunenote.app.data.HellenisticData
import com.fortunenote.app.data.PrenatalSyzygyData
import com.fortunenote.app.data.WesternTraditionalData
import com.fortunenote.app.ui.MedievalTradSubTab
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

@Composable
fun SectionCopyButton(
    title: String,
    textProvider: () -> String
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    val copiedMsg = context.getString(R.string.copied_section_fmt, title)
    IconButton(
        onClick = {
            context.copyTextToClipboard(
                label = title,
                text = textProvider(),
                toastMessage = copiedMsg
            )
        },
        modifier = Modifier.size(22.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = copiedMsg,
            tint = colors.textSecondary,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun WesternTraditionalSection(
    data: WesternTraditionalData?,
    hellenistic: HellenisticData? = null,
    isHorary: Boolean = false
) {
    if (hellenistic != null) {
        HellenisticSubSection(hellenistic)
        return
    }
    if (data == null) return

    var selectedSubTab by remember { mutableStateOf(MedievalTradSubTab.DIGNITIES) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AstroEnumSubTabBar(
            entries = MedievalTradSubTab.entries,
            selected = selectedSubTab,
            labelOf = { it.label },
            onSelect = { selectedSubTab = it }
        )

        when (selectedSubTab) {
            MedievalTradSubTab.DIGNITIES -> DignitiesMatrixSubSection(data)
            MedievalTradSubTab.HOURS_MOON -> HoursAndMoonSubSection(data, isHorary)
            MedievalTradSubTab.RECEPTIONS_CUSPS -> ReceptionsAndCuspsSubSection(data)
            MedievalTradSubTab.LOTS_STARS -> LotsAndStarsSubSection(data)
        }
    }
}

@Composable
internal fun PrenatalSyzygyCard(san: PrenatalSyzygyData) {
    AstroPanelCard(title = "Prenatal Syzygy (SAN)") {
        val tiles = listOf(
            MetricTileItem("TYPE", san.syzygyType.uppercase(Locale.US)),
            MetricTileItem("DEGREE", formatSignAndDeg(san.signIndex, san.signDegree)),
            MetricTileItem("UTC DATE", san.exactDatetimeUtc.take(16))
        )
        CompactMetricGrid(items = tiles, columns = 3)
    }
}

@Composable
internal fun ArabicLotsTableCard(
    title: String,
    rulerColumnHeader: String,
    lots: List<ArabicPartData>,
    copyLabel: String? = null
) {
    if (lots.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = title,
        contentPadding = PaddingValues(0.dp),
        headerAction = copyLabel?.let { label ->
            {
                SectionCopyButton(label) {
                    buildString {
                        appendLine("[$label]")
                        lots.forEach { lot ->
                            appendLine("${lot.name}: ${formatSignAndDeg(lot.signIndex, lot.signDegree)} (H${lot.houseNumber}, $rulerColumnHeader: ${bodyCode(lot.ruler)})")
                        }
                    }.trimEnd()
                }
            }
        }
    ) {
        val cols = listOf(
            TableColSpec("LOT", 1.5f, TextAlign.Start),
            TableColSpec("POSITION", 1.25f, TextAlign.Start, monospace = true),
            TableColSpec("H", 0.55f, TextAlign.Center, monospace = true),
            TableColSpec(rulerColumnHeader, 0.75f, TextAlign.Center, monospace = true),
            TableColSpec("FORMULA", 1.4f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        lots.forEachIndexed { idx, part ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(part.name, colors.textPrimary, FontWeight.SemiBold),
                    TableCellData(formatSignAndDeg(part.signIndex, part.signDegree), colors.textPrimary),
                    TableCellData("${part.houseNumber}", colors.textSecondary),
                    TableCellData(bodyCode(part.ruler), colors.celestialBlue, FontWeight.Bold),
                    TableCellData(part.formula.ifBlank { "-" }, colors.textSecondary)
                )
            )
        }
    }
}

@Composable
internal fun FixedStarConjunctionsCard(conjunctions: List<FixedStarConjunctionData>) {
    val colors = AstroTheme.colors
    var expandedStar by remember { mutableStateOf<String?>(null) }

    AstroPanelCard(
        title = "Fixed Star Conjunctions",
        subtitle = "Tap row to view traditional nature & meaning",
        contentPadding = PaddingValues(0.dp)
    ) {
        if (conjunctions.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                Text("No active fixed star conjunctions within orb.", fontSize = 12.sp, color = colors.textSecondary)
            }
        } else {
            val cols = listOf(
                TableColSpec("STAR", 1.5f, TextAlign.Start),
                TableColSpec("BODY", 0.75f, TextAlign.Center, monospace = true),
                TableColSpec("ORB", 0.85f, TextAlign.End, monospace = true),
                TableColSpec("NATURE", 0.95f, TextAlign.Center, monospace = true),
                TableColSpec("STATUS", 0.95f, TextAlign.End, monospace = true)
            )
            AstroTableHeader(cols)
            conjunctions.forEachIndexed { idx, fsc ->
                val key = "${fsc.starName}_${fsc.bodyName}"
                val isExp = expandedStar == key
                AstroTableRow(
                    columns = cols,
                    striped = idx % 2 == 1,
                    onClick = { expandedStar = if (isExp) null else key },
                    cells = listOf(
                        TableCellData(fsc.starName, colors.textPrimary, FontWeight.Bold),
                        TableCellData(bodyCode(fsc.bodyName), colors.celestialBlue, FontWeight.Bold),
                        TableCellData(formatOrb(fsc.orb), colors.textPrimary),
                        TableCellData(fsc.nature, colors.textSecondary),
                        TableCellData(
                            text = if (fsc.isQualified) "QUAL" else "FILT",
                            color = if (fsc.isQualified) colors.celestialBlue else colors.textSecondary,
                            badgeColor = if (fsc.isQualified) colors.celestialBlue else null
                        )
                    )
                )
                if (isExp) {
                    FixedStarDetailDrawer(fsc)
                }
            }
        }
    }
}

@Composable
private fun FixedStarDetailDrawer(fsc: FixedStarConjunctionData) {
    val colors = AstroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Mag ${fsc.starMagnitude} · Lat ${String.format(Locale.US, "%+.1f°", fsc.starLatitude)} · Max Alt ${String.format(Locale.US, "%+.1f°", fsc.maxAltitude)}",
            fontSize = 10.sp,
            color = colors.textSecondary,
            style = TabularMonoStyle
        )
        if (fsc.meaning.isNotBlank()) {
            Text(text = fsc.meaning, fontSize = 11.sp, color = colors.textPrimary)
        }
    }
    HorizontalDivider(color = colors.border, thickness = 0.5.dp)
}
