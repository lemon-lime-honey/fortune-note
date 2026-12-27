package com.fortunenote.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.data.PlanetaryReturnData
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.mergeSolarAndPlanetaryReturns
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar
import java.util.Locale

@Composable
internal fun PlanetaryReturnsTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    val returns = remember(data) { mergeSolarAndPlanetaryReturns(data) }
    var selectedBodyIdx by remember { mutableIntStateOf(0) }

    if (returns.isEmpty()) {
        AstroPanelCard(title = "Planetary Returns") {
            Text("No planetary returns available for ${data.targetYear}.", fontSize = 12.sp, color = colors.textSecondary)
        }
        return
    }

    val safeIdx = selectedBodyIdx.coerceIn(0, returns.lastIndex)
    val currentReturn = returns[safeIdx]

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroSubTabBar(
            tabs = returns.map { "${bodyCode(it.returnBody)} Return" },
            selectedIndex = safeIdx,
            onSelect = { selectedBodyIdx = it }
        )
        ReturnHeaderCard(currentReturn)
        ReturnPlacementsCard(currentReturn)
        ReturnNatalAspectsCard(currentReturn)
    }
}

@Composable
private fun ReturnHeaderCard(ret: PlanetaryReturnData) {
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = "${ret.returnBody} Return (${ret.targetYear})",
        subtitle = "Exact UTC: ${ret.returnDateUtc}",
        headerAction = {
            SectionCopyButton("${ret.returnBody} Return") {
                buildString {
                    appendLine("[${ret.returnBody} Return (${ret.targetYear})]")
                    appendLine("- Exact UTC: ${ret.returnDateUtc}")
                    appendLine("- Return ASC: ${formatLongitudeSignDeg(ret.ascendant)} | Return MC: ${formatLongitudeSignDeg(ret.midheaven)}")
                    appendLine("- Return Placements:")
                    ret.returnPlanets.forEach { p ->
                        val rx = if (p.isRetrograde) " [Rx]" else ""
                        appendLine("  * ${p.name}: ${formatSignAndDeg(p.signIndex, p.signDegree)} (H${p.houseNumber})$rx")
                    }
                    if (ret.natalAspects.isNotEmpty()) {
                        appendLine("- Return-to-Natal Aspects:")
                        ret.natalAspects.forEach { a ->
                            appendLine("  * Return ${a.returnPoint} ${a.aspectType} Natal ${a.natalPoint} (Orb ${formatOrb(a.orb)})")
                        }
                    }
                }.trimEnd()
            }
        }
    ) {
        CompactMetricGrid(
            items = listOf(
                MetricTileItem("RETURN ASC", formatLongitudeSignDeg(ret.ascendant), "H1", colors.crimsonAlert),
                MetricTileItem("RETURN MC", formatLongitudeSignDeg(ret.midheaven), "H10", colors.celestialBlue),
                MetricTileItem("RETURN ${bodyCode(ret.returnBody)}", formatLongitudeSignDeg(ret.bodyLongitude), if (ret.isRetrograde) "RX" else "DIR")
            ),
            columns = 3
        )
    }
}

@Composable
private fun ReturnPlacementsCard(ret: PlanetaryReturnData) {
    val colors = AstroTheme.colors
    AstroPanelCard(title = "Return Chart Placements", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("BODY", 0.9f, TextAlign.Start, monospace = true),
            TableColSpec("POSITION", 1.4f, TextAlign.Start, monospace = true),
            TableColSpec("RET H", 0.7f, TextAlign.Center, monospace = true),
            TableColSpec("STATE", 0.8f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        ret.returnPlanets.forEachIndexed { idx, p ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(bodyCode(p.name), colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(p.signIndex, p.signDegree), colors.textPrimary),
                    TableCellData("H${p.houseNumber}", colors.textSecondary),
                    TableCellData(
                        text = if (p.isRetrograde) "RETRO" else "DIR",
                        color = if (p.isRetrograde) colors.crimsonAlert else colors.textSecondary,
                        badgeColor = if (p.isRetrograde) colors.crimsonAlert else null
                    )
                )
            )
        }
    }
}

@Composable
private fun ReturnNatalAspectsCard(ret: PlanetaryReturnData) {
    if (ret.natalAspects.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = "Return-to-Natal Aspects", contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("RET", 1.0f, TextAlign.Start, monospace = true),
            TableColSpec("ASPECT", 1.1f, TextAlign.Center, monospace = true),
            TableColSpec("NATAL", 1.0f, TextAlign.Center, monospace = true),
            TableColSpec("ORB", 0.9f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        ret.natalAspects.forEachIndexed { idx, a ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData("R·${bodyCode(a.returnPoint)}", colors.textPrimary, FontWeight.Bold),
                    TableCellData(aspectCode(a.aspectType), aspectSemanticColor(a.aspectType, colors), FontWeight.Bold),
                    TableCellData("N·${bodyCode(a.natalPoint)}", colors.textPrimary, FontWeight.SemiBold),
                    TableCellData(formatOrb(a.orb), colors.textSecondary)
                )
            )
        }
    }
}

private fun shiftTransitCalendar(
    data: PredictiveSuiteData,
    field: Int,
    delta: Int,
    onDateTimeChange: (Int, Int, Int, Int?, Int?) -> Unit
) {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, data.targetYear)
        set(Calendar.MONTH, (data.targetMonth - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, data.targetDay.coerceIn(1, 31))
        set(Calendar.HOUR_OF_DAY, data.targetHour.coerceIn(0, 23))
        set(Calendar.MINUTE, data.targetMinute.coerceIn(0, 59))
        add(field, delta)
    }
    onDateTimeChange(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE)
    )
}

@Composable
internal fun TransitsTabContent(
    data: PredictiveSuiteData,
    onDateTimeChange: (Int, Int, Int, Int?, Int?) -> Unit
) {
    val context = LocalContext.current
    val timestampStr = String.format(
        Locale.US,
        "%04d-%02d-%02d %02d:%02d LOCAL",
        data.targetYear, data.targetMonth, data.targetDay, data.targetHour, data.targetMinute
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroPanelCard(title = "Transit Ephemeris Controls", subtitle = timestampStr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TransitActionChip("NOW") {
                    val now = Calendar.getInstance()
                    onDateTimeChange(
                        now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                        now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)
                    )
                }
                TransitActionChip("DATE...") {
                    DatePickerDialog(
                        context,
                        { _, year, monthZero, day -> onDateTimeChange(year, monthZero + 1, day, data.targetHour, data.targetMinute) },
                        data.targetYear, (data.targetMonth - 1).coerceIn(0, 11), data.targetDay.coerceIn(1, 31)
                    ).show()
                }
                TransitActionChip("TIME...") {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onDateTimeChange(data.targetYear, data.targetMonth, data.targetDay, hour, minute) },
                        data.targetHour.coerceIn(0, 23), data.targetMinute.coerceIn(0, 59), true
                    ).show()
                }
                TransitActionChip("-1D") { shiftTransitCalendar(data, Calendar.DAY_OF_MONTH, -1, onDateTimeChange) }
                TransitActionChip("+1D") { shiftTransitCalendar(data, Calendar.DAY_OF_MONTH, 1, onDateTimeChange) }
                TransitActionChip("-1H") { shiftTransitCalendar(data, Calendar.HOUR_OF_DAY, -1, onDateTimeChange) }
                TransitActionChip("+1H") { shiftTransitCalendar(data, Calendar.HOUR_OF_DAY, 1, onDateTimeChange) }
            }
        }
        ActiveTransitsCard(data, timestampStr)
    }
}

@Composable
private fun ActiveTransitsCard(data: PredictiveSuiteData, timestampStr: String) {
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = "Active Transits to Natal (Orb ≤ 2.0°)",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Active Transits") {
                buildString {
                    appendLine("[Active Transits ($timestampStr)]")
                    if (data.transits.isEmpty()) {
                        appendLine("No active major transits within 2.0° orb.")
                    } else {
                        data.transits.forEach { t ->
                            appendLine("- Transit ${t.transitingPlanet} (${formatLongitudeSignDeg(t.transitingLongitude)}) ${t.aspectType} Natal ${t.natalPlanet} (${formatLongitudeSignDeg(t.natalLongitude)}) (Orb ${formatOrb(t.orb)})")
                        }
                    }
                }.trimEnd()
            }
        }
    ) {
        if (data.transits.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                Text("No active major transits within 2.0° orb.", fontSize = 12.sp, color = colors.textSecondary)
            }
            return@AstroPanelCard
        }
        val cols = listOf(
            TableColSpec("TRANSIT", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("ASPECT", 1.0f, TextAlign.Center, monospace = true),
            TableColSpec("NATAL", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("ORB", 0.8f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        data.transits.forEachIndexed { idx, t ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData("${bodyCode(t.transitingPlanet)} ${formatLongitudeSignDeg(t.transitingLongitude)}", colors.textPrimary, FontWeight.Bold),
                    TableCellData(aspectShortCode(t.aspectType), aspectSemanticColor(t.aspectType, colors), FontWeight.Bold),
                    TableCellData("${bodyCode(t.natalPlanet)} ${formatLongitudeSignDeg(t.natalLongitude)}", colors.textSecondary),
                    TableCellData(formatOrb(t.orb), colors.textPrimary, FontWeight.SemiBold)
                )
            )
        }
    }
}

@Composable
private fun TransitActionChip(label: String, onClick: () -> Unit) {
    val colors = AstroTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, style = TabularMonoStyle, maxLines = 1)
    }
}

@Composable
internal fun PrimaryDirectionsTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = "Primary Directions (Naibod Key)",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Primary Directions") {
                buildString {
                    appendLine("[Primary Directions (Naibod Key, Target Year ${data.targetYear})]")
                    if (data.primaryDirections.isEmpty()) {
                        appendLine("No Primary Directions hits in current window.")
                    } else {
                        data.primaryDirections.forEach { pd ->
                            val aspLabel = if (pd.isConverse) "${pd.aspectType} (Converse)" else pd.aspectType
                            appendLine(String.format(Locale.US, "- %s %s %s (Arc %.2f°, Age %.1fY)", pd.promittor, aspLabel, pd.significator, pd.directionArcDeg, pd.realizationAge))
                        }
                    }
                }.trimEnd()
            }
        }
    ) {
        if (data.primaryDirections.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                Text("No Primary Directions hits in current window.", fontSize = 12.sp, color = colors.textSecondary)
            }
            return@AstroPanelCard
        }
        val cols = listOf(
            TableColSpec("PROMITTOR", 0.95f, TextAlign.Start, monospace = true),
            TableColSpec("ASPECT", 1.05f, TextAlign.Center, monospace = true),
            TableColSpec("SIGNIFICATOR", 1.0f, TextAlign.Center, monospace = true),
            TableColSpec("ARC", 0.85f, TextAlign.End, monospace = true),
            TableColSpec("AGE", 0.85f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        data.primaryDirections.forEachIndexed { idx, pd ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(bodyCode(pd.promittor), colors.textPrimary, FontWeight.Bold),
                    TableCellData(aspectShortCode(pd.aspectType, pd.isConverse), aspectSemanticColor(pd.aspectType, colors), FontWeight.Bold),
                    TableCellData(bodyCode(pd.significator), colors.textPrimary, FontWeight.SemiBold),
                    TableCellData(String.format(Locale.US, "%05.2f°", pd.directionArcDeg), colors.textSecondary),
                    TableCellData(String.format(Locale.US, "%.1fY", pd.realizationAge), colors.celestialBlue, FontWeight.Bold)
                )
            )
        }
    }
}
