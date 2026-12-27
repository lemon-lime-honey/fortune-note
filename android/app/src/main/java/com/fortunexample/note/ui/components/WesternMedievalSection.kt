package com.fortunexample.note.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunexample.note.data.PlanetDignityData
import com.fortunexample.note.data.WesternTraditionalData
import com.fortunexample.note.ui.theme.*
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

@Composable
internal fun DignitiesMatrixSubSection(data: WesternTraditionalData) {
    var expandedPlanet by remember { mutableStateOf<String?>(null) }

    AstroPanelCard(
        title = "Essential & Accidental Dignities",
        subtitle = "Tap any row to inspect Accidental Lilly score breakdown",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Dignities") {
                buildString {
                    appendLine("[Essential & Accidental Dignities]")
                    data.planetDignities.forEach { d ->
                        appendLine(
                            "${bodyCode(d.planet)} (${formatSignAndDeg(d.signIndex, d.signDegree)}, H${d.houseNumber}): " +
                                "Ess ${formatSignedScore(d.essentialScore)}, Acc ${formatSignedScore(d.accidentalScore)}, Total ${formatSignedScore(d.totalLillyScore)}"
                        )
                    }
                }.trimEnd()
            }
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
            val essColor = when { d.essentialScore > 0 -> CelestialBlue; d.essentialScore < 0 -> CrimsonAlert; else -> TextSecondary }
            val totColor = when { d.totalLillyScore >= 5 -> CelestialBlue; d.totalLillyScore <= -5 -> CrimsonAlert; else -> TextPrimary }
            val isExpanded = expandedPlanet == d.planet
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                onClick = { expandedPlanet = if (isExpanded) null else d.planet },
                cells = listOf(
                    TableCellData(bodyCode(d.planet), TextPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(d.signIndex, d.signDegree), TextPrimary),
                    TableCellData("${d.houseNumber}", TextSecondary),
                    TableCellData(essentialDignityTags(d), essColor, FontWeight.SemiBold),
                    TableCellData(formatSignedScore(d.essentialScore), essColor, FontWeight.SemiBold),
                    TableCellData(formatSignedScore(d.accidentalScore), TextSecondary),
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
    val reasons = d.accidentalFactors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceLight)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "${d.planet.uppercase(Locale.US)} ACCIDENTAL BREAKDOWN",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            style = TabularMonoStyle
        )
        if (reasons.isEmpty()) {
            Text("No accidental modifiers recorded.", fontSize = 11.sp, color = TextSecondary)
        } else {
            reasons.forEach { r ->
                Text(
                    text = "• $r",
                    fontSize = 11.sp,
                    color = TextPrimary,
                    style = TabularSansStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    HorizontalDivider(color = BorderColor, thickness = 0.5.dp)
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
    val ph = data.planetaryHours
    AstroPanelCard(
        title = if (isHorary) "Planetary Hours & Radicality" else "Planetary Hours",
        headerAction = if (isHorary) {
            {
                AstroStatusBadge(
                    text = if (ph.isRadical) "RADICAL" else "NON-RADICAL",
                    color = if (ph.isRadical) CelestialBlue else CrimsonAlert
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
            Text(ph.radicalityReason, fontSize = 11.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (isHorary && ph.considerations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            ph.considerations.forEach { c ->
                Text("• $c", fontSize = 11.sp, color = CrimsonAlert, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LunarConditionCard(data: WesternTraditionalData, isHorary: Boolean) {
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
                highlightColor = if (mc.isVoidOfCourse) CrimsonAlert else CelestialBlue
            ),
            MetricTileItem(
                tag = "VIA COMBUSTA",
                primary = if (mc.isViaCombusta) "YES" else "CLEAR",
                secondary = "15°LIB-15°SCO",
                highlightColor = if (mc.isViaCombusta) CrimsonAlert else null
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
                Text("NEXT APPLYING ASPECT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary, style = TabularMonoStyle)
                Text(
                    text = mc.nextApplyingAspect ?: "None before sign exit",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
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
                    TableCellData(mr.receptionType.uppercase(Locale.US), CelestialBlue, FontWeight.Bold),
                    TableCellData("${bodyCode(mr.planet1)} ↔ ${bodyCode(mr.planet2)} · ${mr.description}", TextPrimary)
                )
            )
        }
        perf.translationOfLight.forEach {
            AstroTableRow(cols, listOf(TableCellData("TRANSLATION", CelestialBlue, FontWeight.Bold), TableCellData(it, TextPrimary)))
        }
        perf.collectionOfLight.forEach {
            AstroTableRow(cols, listOf(TableCellData("COLLECTION", CelestialBlue, FontWeight.Bold), TableCellData(it, TextPrimary)))
        }
        perf.besiegement.forEach {
            AstroTableRow(cols, listOf(TableCellData("BESIEGEMENT", CrimsonAlert, FontWeight.Bold), TableCellData(it, CrimsonAlert)))
        }
    }
}

@Composable
private fun HouseCuspAlmutensCard(data: WesternTraditionalData) {
    if (data.cuspDignities.isEmpty()) return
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
                    TableCellData("H${c.houseNumber}", TextPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(c.signIndex, c.signDegree), TextPrimary),
                    TableCellData(bodyCode(c.domicile), TextSecondary),
                    TableCellData(c.exaltation?.let { bodyCode(it) } ?: "-", TextSecondary),
                    TableCellData(bodyCode(c.triplicity), TextSecondary),
                    TableCellData(bodyCode(c.term), TextSecondary),
                    TableCellData("${bodyCode(c.almuten)}(${c.almutenScore})", CelestialBlue, FontWeight.Bold)
                )
            )
        }
    }
}

@Composable
private fun AntisciaTableCard(data: WesternTraditionalData) {
    if (data.antiscia.isEmpty()) return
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
                    TableCellData(bodyCode(a.bodyName), TextPrimary, FontWeight.Bold),
                    TableCellData(formatLongitudeSignDeg(a.trueLongitude), TextSecondary),
                    TableCellData(formatSignAndDeg(a.antiscionSignIndex, a.antiscionDegree), CelestialBlue, FontWeight.SemiBold),
                    TableCellData(formatLongitudeSignDeg(a.contraAntiscionLongitude), TextSecondary)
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
