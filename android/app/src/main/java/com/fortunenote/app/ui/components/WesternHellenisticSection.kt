package com.fortunenote.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fortunenote.app.data.HellenisticData
import com.fortunenote.app.ui.theme.AstroTheme

@Composable
internal fun HellenisticSubSection(h: HellenisticData) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HellenisticAnglesCard(h)
        HellenisticConditionsCard(h)
        ArabicLotsTableCard(
            title = "Hellenistic Lots (Vettius Valens)",
            rulerColumnHeader = "LORD",
            lots = h.lots,
            copyLabel = "Hellenistic Lots"
        )
        h.prenatalSyzygy?.let { PrenatalSyzygyCard(it) }
        FixedStarConjunctionsCard(h.fixedStarConjunctions)
    }
}

@Composable
private fun HellenisticAnglesCard(h: HellenisticData) {
    AstroPanelCard(
        title = "Hellenistic Angles (Whole Sign)",
        headerAction = {
            SectionCopyButton("Hellenistic Angles") {
                "ASC: ${formatSignAndDeg(h.angles.ascendantSign, h.angles.ascendantDegree)} (H1) | " +
                    "MC: ${formatSignAndDeg(h.angles.midheavenSign, h.angles.midheavenDegree)} (H${h.angles.midheavenHouse})"
            }
        }
    ) {
        CompactMetricGrid(
            items = listOf(
                MetricTileItem("ASCENDANT", formatSignAndDeg(h.angles.ascendantSign, h.angles.ascendantDegree), "H1"),
                MetricTileItem("MIDHEAVEN", formatSignAndDeg(h.angles.midheavenSign, h.angles.midheavenDegree), "H${h.angles.midheavenHouse}"),
                MetricTileItem("MC IN 10TH", if (h.angles.isMcIn10th) "YES" else "NO (H${h.angles.midheavenHouse})")
            ),
            columns = 3
        )
    }
}

@Composable
private fun HellenisticConditionsCard(h: HellenisticData) {
    if (h.planetConditions.isEmpty()) return
    AstroPanelCard(
        title = "Planetary Conditions, Egyptian Bounds & Triplicity",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Hellenistic Conditions") {
                buildString {
                    appendLine("[Hellenistic Conditions, Bounds & Triplicity]")
                    h.planetConditions.forEach { pc ->
                        val tripTag = if (pc.isInTriplicity) " · In Triplicity" else ""
                        val lordTag = if (pc.isRulerOfAsc) " · Lord of ASC" else ""
                        appendLine(
                            "${bodyCode(pc.name)} (${formatSignAndDeg(pc.signIndex, pc.signDegree)}, H${pc.houseNumber}): " +
                                "${pc.conditionLabel}, Bound ${bodyCode(pc.boundRuler)}$tripTag$lordTag"
                        )
                    }
                }.trimEnd()
            }
        }
    ) {
        val cols = listOf(
            TableColSpec("BODY", 0.8f, TextAlign.Start, monospace = true),
            TableColSpec("POSITION", 1.25f, TextAlign.Start, monospace = true),
            TableColSpec("H", 0.45f, TextAlign.Center, monospace = true),
            TableColSpec("BOUND", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("TRIP", 0.65f, TextAlign.Center, monospace = true),
            TableColSpec("CONDITION", 1.35f, TextAlign.End)
        )
        AstroTableHeader(cols)
        val colors = AstroTheme.colors
        h.planetConditions.forEachIndexed { idx, pc ->
            val condColor = when {
                pc.isInDomicile || pc.isInExaltation -> colors.celestialBlue
                pc.isInFall -> colors.crimsonAlert
                else -> colors.textSecondary
            }
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(bodyCode(pc.name), if (pc.isRulerOfAsc) colors.celestialBlue else colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(pc.signIndex, pc.signDegree), colors.textPrimary),
                    TableCellData("${pc.houseNumber}", colors.textSecondary),
                    TableCellData(if (pc.boundRuler.isNotBlank()) bodyCode(pc.boundRuler) else "-", colors.textSecondary),
                    TableCellData(
                        text = if (pc.isInTriplicity) "YES" else "-",
                        color = if (pc.isInTriplicity) colors.celestialBlue else colors.textSecondary,
                        fontWeight = if (pc.isInTriplicity) FontWeight.Bold else FontWeight.Normal
                    ),
                    TableCellData(pc.conditionLabel.ifBlank { "Peregrine" }, condColor, FontWeight.Medium)
                )
            )
        }
    }
}
