package com.fortunenote.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
            SectionCopyButton("${ret.returnBody} Return") { formatPlanetaryReturnCopyText(ret) }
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
                    retrogradeStateCell(p.isRetrograde, colors)
                )
            )
        }
    }
}

@Composable
private fun ReturnNatalAspectsCard(ret: PlanetaryReturnData) {
    if (ret.natalAspects.isEmpty()) return
    AstroPanelCard(title = "Return-to-Natal Aspects", contentPadding = PaddingValues(0.dp)) {
        AstroContactAspectTable(
            movingHeader = "RET",
            emptyMessage = "",
            rows = ret.natalAspects.map { a ->
                ContactAspectRow(
                    movingText = "R·${bodyCode(a.returnPoint)}",
                    aspectType = a.aspectType,
                    natalText = "N·${bodyCode(a.natalPoint)}",
                    orb = a.orb
                )
            }
        )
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
                AstroActionChip("NOW", onClick = {
                    val now = Calendar.getInstance()
                    onDateTimeChange(
                        now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                        now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)
                    )
                })
                AstroActionChip("DATE...", onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, monthZero, day -> onDateTimeChange(year, monthZero + 1, day, data.targetHour, data.targetMinute) },
                        data.targetYear, (data.targetMonth - 1).coerceIn(0, 11), data.targetDay.coerceIn(1, 31)
                    ).show()
                })
                AstroActionChip("TIME...", onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onDateTimeChange(data.targetYear, data.targetMonth, data.targetDay, hour, minute) },
                        data.targetHour.coerceIn(0, 23), data.targetMinute.coerceIn(0, 59), true
                    ).show()
                })
                AstroActionChip("-1D", onClick = { shiftTransitCalendar(data, Calendar.DAY_OF_MONTH, -1, onDateTimeChange) })
                AstroActionChip("+1D", onClick = { shiftTransitCalendar(data, Calendar.DAY_OF_MONTH, 1, onDateTimeChange) })
                AstroActionChip("-1H", onClick = { shiftTransitCalendar(data, Calendar.HOUR_OF_DAY, -1, onDateTimeChange) })
                AstroActionChip("+1H", onClick = { shiftTransitCalendar(data, Calendar.HOUR_OF_DAY, 1, onDateTimeChange) })
            }
        }
        ActiveTransitsCard(data, timestampStr)
    }
}

@Composable
private fun ActiveTransitsCard(data: PredictiveSuiteData, timestampStr: String) {
    AstroPanelCard(
        title = "Active Transits to Natal (Orb ≤ 2.0°)",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Active Transits") { formatActiveTransitsCopyText(data, timestampStr) }
        }
    ) {
        AstroContactAspectTable(
            movingHeader = "TRANSIT",
            emptyMessage = "No active major transits within 2.0° orb.",
            movingWeight = 1.3f,
            natalWeight = 1.3f,
            natalAlign = TextAlign.Start,
            rows = data.transits.map { t ->
                ContactAspectRow(
                    movingText = "${bodyCode(t.transitingPlanet)} ${formatLongitudeSignDeg(t.transitingLongitude)}",
                    aspectType = t.aspectType,
                    natalText = "${bodyCode(t.natalPlanet)} ${formatLongitudeSignDeg(t.natalLongitude)}",
                    orb = t.orb,
                    shortAspectLabel = true
                )
            }
        )
    }
}

@Composable
internal fun PrimaryDirectionsTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    AstroPanelCard(
        title = "Primary Directions (Naibod Key)",
        contentPadding = PaddingValues(0.dp),
        headerAction = {
            SectionCopyButton("Primary Directions") { formatPrimaryDirectionsCopyText(data) }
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
