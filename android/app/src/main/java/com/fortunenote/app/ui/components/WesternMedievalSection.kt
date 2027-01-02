package com.fortunenote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.data.PlanetDignityData
import com.fortunenote.app.data.WesternTraditionalData
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

private fun essentialDignityTags(d: PlanetDignityData): String = buildList {
    if (d.isInDomicile) add("DOM")
    if (d.isInExaltation) add("EXA")
    if (d.isInTriplicity) add("TRI")
    if (d.isInTerm) add("TRM")
    if (d.isInFace) add("FAC")
    if (d.isInDetriment) add("DET")
    if (d.isInFall) add("FAL")
    if (d.isPeregrine && isEmpty()) add("PER")
}.joinToString("·").ifEmpty { "-" }

private fun formatDignitiesCopyText(dignities: List<PlanetDignityData>): String = buildString {
    appendLine("[Essential & Accidental Dignities]")
    dignities.forEach { d ->
        appendLine(
            "${bodyCode(d.planet)} (${formatSignAndDeg(d.signIndex, d.signDegree)}, H${d.houseNumber}): " +
                "Ess ${formatSignedScore(d.essentialScore)}, Acc ${formatSignedScore(d.accidentalScore)}, Total ${formatSignedScore(d.totalLillyScore)}"
        )
    }
}.trimEnd()

@Composable
internal fun DignitiesMatrixSubSection(data: WesternTraditionalData) {
    val colors = AstroTheme.colors
    var expandedPlanet by remember { mutableStateOf<String?>(null) }

    AstroPanelCard(
        title = "Essential & Accidental Dignities",
        subtitle = "Tap any row to inspect Accidental Lilly score breakdown",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Dignities") { formatDignitiesCopyText(data.planetDignities) }
        }
    ) {
        val cols = listOf(
            TableColSpec("BODY", 0.95f, TextAlign.Start, monospace = true),
            TableColSpec("POS", 1.35f, TextAlign.Start, monospace = true),
            TableColSpec("H", 0.55f, TextAlign.Center, monospace = true),
            TableColSpec("ESSENTIAL", 1.55f, TextAlign.Start, monospace = true),
            TableColSpec("ESS", 0.65f, TextAlign.End, monospace = true),
            TableColSpec("ACC", 0.65f, TextAlign.End, monospace = true),
            TableColSpec("TOT", 0.75f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        data.planetDignities.forEachIndexed { idx, d ->
            val essColor = when {
                d.essentialScore > 0 -> colors.celestialBlue
                d.essentialScore < 0 -> colors.crimsonAlert
                else -> colors.textSecondary
            }
            val totColor = when {
                d.totalLillyScore >= 5 -> colors.celestialBlue
                d.totalLillyScore <= -5 -> colors.crimsonAlert
                else -> colors.textPrimary
            }
            val isExpanded = expandedPlanet == d.planet
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                onClick = { expandedPlanet = if (isExpanded) null else d.planet },
                cells = listOf(
                    TableCellData(bodyCode(d.planet), colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(d.signIndex, d.signDegree), colors.textPrimary),
                    TableCellData("${d.houseNumber}", colors.textSecondary),
                    TableCellData(essentialDignityTags(d), essColor, FontWeight.SemiBold),
                    TableCellData(formatSignedScore(d.essentialScore), essColor, FontWeight.SemiBold),
                    TableCellData(formatSignedScore(d.accidentalScore), colors.textSecondary),
                    TableCellData(formatSignedScore(d.totalLillyScore), totColor, FontWeight.Bold)
                )
            )
            if (isExpanded) {
                AccidentalBreakdownDrawer(d)
            }
        }
    }
}

@Composable
private fun AccidentalBreakdownDrawer(d: PlanetDignityData) {
    val colors = AstroTheme.colors
    val reasons = d.accidentalFactors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "${d.planet.uppercase(Locale.US)} ACCIDENTAL BREAKDOWN",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
            style = TabularMonoStyle
        )
        if (reasons.isEmpty()) {
            Text("No accidental modifiers recorded.", fontSize = 11.sp, color = colors.textSecondary)
        } else {
            reasons.forEach { r ->
                Text(
                    text = "• $r",
                    fontSize = 11.sp,
                    color = colors.textPrimary,
                    style = TabularSansStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    HorizontalDivider(color = colors.border, thickness = 0.5.dp)
}

@Composable
internal fun HoursAndMoonSubSection(
    data: WesternTraditionalData,
    isHorary: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PlanetaryHoursCard(data, isHorary)
        LunarConditionCard(data, isHorary)
        data.prenatalSyzygy?.let { PrenatalSyzygyCard(it) }
    }
}

@Composable
private fun PlanetaryHoursCard(data: WesternTraditionalData, isHorary: Boolean) {
    val colors = AstroTheme.colors
    val ph = data.planetaryHours
    AstroPanelCard(
        title = if (isHorary) "Planetary Hours & Radicality" else "Planetary Hours",
        headerAction = if (isHorary) {
            {
                AstroStatusBadge(
                    text = if (ph.isRadical) "RADICAL" else "NON-RADICAL",
                    color = if (ph.isRadical) colors.celestialBlue else colors.crimsonAlert
                )
            }
        } else null
    ) {
        val baseItems = listOf(
            MetricTileItem("DAY RULER", bodyCode(ph.dayRuler), ph.dayRuler),
            MetricTileItem("HOUR RULER", bodyCode(ph.hourRuler), ph.hourRuler),
            MetricTileItem("HOUR NO.", "#${ph.hourNumber}", if (ph.isDayHour) "DIURNAL" else "NOCTURNAL")
        )
        val items = if (isHorary) {
            baseItems + MetricTileItem("STATUS", if (ph.isRadical) "MATCH" else "WARN", "HORARY")
        } else {
            baseItems
        }
        CompactMetricGrid(items = items, columns = items.size)
        if (isHorary && ph.radicalityReason.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(ph.radicalityReason, fontSize = 11.sp, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (isHorary && ph.considerations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            ph.considerations.forEach { c ->
                Text("• $c", fontSize = 11.sp, color = colors.crimsonAlert, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LunarConditionCard(data: WesternTraditionalData, isHorary: Boolean) {
    val colors = AstroTheme.colors
    val mc = data.moonCondition
    val baseItems = listOf(
        MetricTileItem("PHASE", mc.lunarPhaseName.uppercase(Locale.US), if (mc.isWaxing) "WAX" else "WAN"),
        MetricTileItem("ELONGATION", String.format(Locale.US, "%.1f°", mc.elongationDeg), "SUN-MON")
    )
    val items = if (isHorary) {
        baseItems + listOf(
            MetricTileItem(
                tag = "VOID OF COURSE",
                primary = if (mc.isVoidOfCourse) "YES (VOC)" else "NO (ACTIVE)",
                secondary = if (mc.isInTinctureException) "EXEMPT" else "",
                highlightColor = if (mc.isVoidOfCourse) colors.crimsonAlert else colors.celestialBlue
            ),
            MetricTileItem(
                tag = "VIA COMBUSTA",
                primary = if (mc.isViaCombusta) "YES" else "CLEAR",
                secondary = "15°LIB-15°SCO",
                highlightColor = if (mc.isViaCombusta) colors.crimsonAlert else null
            )
        )
    } else {
        baseItems
    }

    AstroPanelCard(title = if (isHorary) "Lunar Phase & Condition" else "Lunar Phase") {
        CompactMetricGrid(items = items, columns = 2)
        if (isHorary) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NEXT APPLYING ASPECT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary, style = TabularMonoStyle)
                Text(
                    text = mc.nextApplyingAspect ?: "None before sign exit",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    style = TabularMonoStyle,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun ReceptionsAndCuspsSubSection(data: WesternTraditionalData) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReceptionsAndPerfectionCard(data)
        HouseCuspAlmutensCard(data)
        AntisciaTableCard(data)
    }
}

@Composable
private fun ReceptionsAndPerfectionCard(data: WesternTraditionalData) {
    val colors = AstroTheme.colors
    val perf = data.perfection
    val hasRows = data.mutualReceptions.isNotEmpty() ||
        perf.translationOfLight.isNotEmpty() ||
        perf.collectionOfLight.isNotEmpty() ||
        perf.besiegement.isNotEmpty()
    if (!hasRows) return

    AstroPanelCard(title = "Mutual Receptions & Perfection", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("TYPE", 1.1f, TextAlign.Start, monospace = true),
            TableColSpec("BODIES / DETAIL", 2.9f, TextAlign.Start)
        )
        AstroTableHeader(cols)
        data.mutualReceptions.forEachIndexed { idx, mr ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(mr.receptionType.uppercase(Locale.US), colors.celestialBlue, FontWeight.Bold),
                    TableCellData("${bodyCode(mr.planet1)} ↔ ${bodyCode(mr.planet2)} · ${mr.description}", colors.textPrimary)
                )
            )
        }
        perf.translationOfLight.forEach {
            AstroTableRow(cols, listOf(TableCellData("TRANSLATION", colors.celestialBlue, FontWeight.Bold), TableCellData(it, colors.textPrimary)))
        }
        perf.collectionOfLight.forEach {
            AstroTableRow(cols, listOf(TableCellData("COLLECTION", colors.celestialBlue, FontWeight.Bold), TableCellData(it, colors.textPrimary)))
        }
        perf.besiegement.forEach {
            AstroTableRow(cols, listOf(TableCellData("BESIEGEMENT", colors.crimsonAlert, FontWeight.Bold), TableCellData(it, colors.crimsonAlert)))
        }
    }
}

@Composable
private fun HouseCuspAlmutensCard(data: WesternTraditionalData) {
    if (data.cuspDignities.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = "House Cusp Rulers & Almutens", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("H", 0.55f, TextAlign.Start, monospace = true),
            TableColSpec("CUSP", 1.35f, TextAlign.Start, monospace = true),
            TableColSpec("DOM", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("EXA", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("TRI", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("TRM", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("ALM", 0.9f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        data.cuspDignities.forEachIndexed { idx, c ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData("H${c.houseNumber}", colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(c.signIndex, c.signDegree), colors.textPrimary),
                    TableCellData(bodyCode(c.domicile), colors.textSecondary),
                    TableCellData(c.exaltation?.let { bodyCode(it) } ?: "-", colors.textSecondary),
                    TableCellData(bodyCode(c.triplicity), colors.textSecondary),
                    TableCellData(bodyCode(c.term), colors.textSecondary),
                    TableCellData("${bodyCode(c.almuten)}(${c.almutenScore})", colors.celestialBlue, FontWeight.Bold)
                )
            )
        }
    }
}

@Composable
private fun AntisciaTableCard(data: WesternTraditionalData) {
    if (data.antiscia.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = "Antiscia & Contra-Antiscia", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("BODY", 0.9f, TextAlign.Start, monospace = true),
            TableColSpec("NATAL", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("ANTISCION", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("CONTRA", 1.3f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        data.antiscia.forEachIndexed { idx, a ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(bodyCode(a.bodyName), colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatLongitudeSignDeg(a.trueLongitude), colors.textSecondary),
                    TableCellData(formatSignAndDeg(a.antiscionSignIndex, a.antiscionDegree), colors.celestialBlue, FontWeight.SemiBold),
                    TableCellData(formatLongitudeSignDeg(a.contraAntiscionLongitude), colors.textSecondary)
                )
            )
        }
    }
}

@Composable
internal fun LotsAndStarsSubSection(data: WesternTraditionalData) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArabicLotsTableCard(
            title = "Arabic Parts & Lots",
            rulerColumnHeader = "RULER",
            lots = data.arabicParts
        )
        FixedStarConjunctionsCard(data.fixedStarConjunctions)
    }
}
