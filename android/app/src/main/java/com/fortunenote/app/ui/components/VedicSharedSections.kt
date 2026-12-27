package com.fortunenote.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.data.VedicArudhaPadaData
import com.fortunenote.app.data.VedicChartData
import com.fortunenote.app.data.VedicDrishtiData
import com.fortunenote.app.data.VedicPanchangaData
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

@Composable
fun VedicPlacementsTableCard(
    v: VedicChartData,
    title: String,
    subtitle: String
) {
    val colors = AstroTheme.colors
    AstroPanelCard(title = title, subtitle = subtitle, contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("GRAHA", 0.8f, TextAlign.Start, monospace = true),
            TableColSpec("RASI & DEG", 1.3f, TextAlign.Start, monospace = true),
            TableColSpec("H", 0.5f, TextAlign.Center, monospace = true),
            TableColSpec("NAKSHATRA", 1.45f, TextAlign.Start, monospace = true),
            TableColSpec("STATUS", 1.1f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        v.planets.forEachIndexed { idx, p ->
            val status = formatVedicGrahaStatus(p, colors)
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(vedicGrahaCode(p.name), colors.textPrimary, FontWeight.Bold),
                    TableCellData(formatSignAndDeg(p.signIndex, p.signDegree), colors.textPrimary),
                    TableCellData("${p.house}", colors.textSecondary),
                    TableCellData("${p.nakshatraName.take(8)} P${p.nakshatraPada}", colors.textSecondary),
                    TableCellData(status.tag, status.color, FontWeight.Bold)
                )
            )
        }
    }
}

@Composable
fun VedicPanchangaCard(
    pan: VedicPanchangaData,
    title: String
) {
    if (pan.tithiName.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = title, contentPadding = PaddingValues(0.dp)) {
        val cols = listOf(
            TableColSpec("LIMB", 1.1f, TextAlign.Start, monospace = true),
            TableColSpec("VALUE", 1.9f, TextAlign.Start),
            TableColSpec("META / LORD", 1.2f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        val rows = listOf(
            Triple("TITHI", pan.tithiName, "#${pan.tithiNumber} · ${pan.paksha.take(6).uppercase(Locale.US)}" to colors.celestialBlue),
            Triple("VARA", pan.varaName, "LORD ${vedicGrahaCode(pan.varaLord)}" to colors.textSecondary),
            Triple("NAKSHATRA", "${pan.nakshatraName} (Pada ${pan.nakshatraPada})", "LORD ${vedicGrahaCode(pan.nakshatraLord)}" to colors.celestialBlue),
            Triple("YOGA", pan.yogaName, "-" to colors.textSecondary),
            Triple("KARANA", pan.karanaName, "-" to colors.textSecondary)
        )
        rows.forEachIndexed { idx, (limb, value, meta) ->
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData(limb, colors.textSecondary, FontWeight.Bold),
                    TableCellData(value, colors.textPrimary, FontWeight.SemiBold),
                    TableCellData(meta.first, meta.second)
                )
            )
        }
    }
}

@Composable
fun VedicArudhaPadasCard(
    padas: List<VedicArudhaPadaData>,
    title: String
) {
    if (padas.isEmpty()) return
    val colors = AstroTheme.colors
    AstroPanelCard(title = title) {
        val tiles = padas.map { ap ->
            MetricTileItem(
                tag = ap.code,
                primary = signCode(ap.signIndex),
                secondary = "H${ap.houseFromLagna}",
                highlightColor = if (ap.code == "AL" || ap.code == "UL") colors.celestialBlue else null
            )
        }
        CompactMetricGrid(items = tiles, columns = 4)
    }
}

@Composable
fun VedicDrishtiCard(
    drishti: List<VedicDrishtiData>,
    title: String,
    targetColumnHeader: String
) {
    val colors = AstroTheme.colors
    val notable = drishti.filter { it.aspectedPlanets.isNotEmpty() || it.aspectOffset != 7 }
    AstroPanelCard(title = title, contentPadding = PaddingValues(0.dp)) {
        if (notable.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                Text("No active Graha Drishti.", fontSize = 12.sp, color = colors.textSecondary)
            }
            return@AstroPanelCard
        }
        val cols = listOf(
            TableColSpec("SOURCE", 0.95f, TextAlign.Start, monospace = true),
            TableColSpec("DRISHTI", 0.85f, TextAlign.Center, monospace = true),
            TableColSpec(targetColumnHeader, 1.15f, TextAlign.Center, monospace = true),
            TableColSpec("OCCUPANTS", 1.35f, TextAlign.End, monospace = true)
        )
        AstroTableHeader(cols)
        notable.forEachIndexed { idx, d ->
            val occText = if (d.aspectedPlanets.isEmpty()) "- (EMPTY)" else d.aspectedPlanets.joinToString(" ") { vedicGrahaCode(it) }
            AstroTableRow(
                columns = cols,
                striped = idx % 2 == 1,
                cells = listOf(
                    TableCellData("${vedicGrahaCode(d.fromPlanet)} (H${d.fromHouse})", colors.textPrimary, FontWeight.Bold),
                    TableCellData("${d.aspectOffset}TH", colors.celestialBlue, FontWeight.Bold),
                    TableCellData("H${d.targetHouse}·${signCode(d.targetSign)}", colors.textSecondary),
                    TableCellData(
                        text = occText,
                        color = if (d.aspectedPlanets.isEmpty()) colors.textSecondary else colors.textPrimary,
                        fontWeight = if (d.aspectedPlanets.isEmpty()) FontWeight.Normal else FontWeight.SemiBold
                    )
                )
            )
        }
    }
}
