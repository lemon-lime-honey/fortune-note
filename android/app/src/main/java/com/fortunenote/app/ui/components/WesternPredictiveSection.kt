package com.fortunenote.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.data.PredictiveAspectData
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.SecondaryProgressionData
import com.fortunenote.app.data.computeCompletedAge
import com.fortunenote.app.ui.PredictiveTechniqueTab
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

data class PredictiveControlState(
    val targetYear: Int,
    val targetMonth: Int,
    val targetDay: Int,
    val isLoading: Boolean,
    val error: String? = null,
    val onRetry: () -> Unit = {},
    val onYearChange: (Int) -> Unit,
    val onDateTimeChange: (Int, Int, Int, Int?, Int?) -> Unit
)

@Composable
fun WesternPredictiveSection(
    profile: ProfileDto,
    predictiveData: PredictiveSuiteData?,
    control: PredictiveControlState
) {
    val colors = AstroTheme.colors
    var selectedTechTab by remember { mutableStateOf(PredictiveTechniqueTab.PROFECTIONS) }
    val resolvedAge = predictiveData?.age ?: computeCompletedAge(
        birthYear = profile.birthYear,
        birthMonth = profile.birthMonth,
        birthDay = profile.birthDay,
        targetYear = control.targetYear,
        targetMonth = control.targetMonth,
        targetDay = control.targetDay
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PredictiveYearControlBar(
            targetYear = control.targetYear,
            resolvedAge = resolvedAge,
            isLoading = control.isLoading,
            onYearChange = control.onYearChange
        )
        AstroEnumSubTabBar(
            entries = PredictiveTechniqueTab.entries,
            selected = selectedTechTab,
            labelOf = { it.label },
            onSelect = { selectedTechTab = it }
        )

        when {
            predictiveData == null && control.error != null && !control.isLoading -> {
                DomainErrorCard(message = control.error, onRetry = control.onRetry)
            }
            predictiveData == null -> {
                AstroPanelCard(title = "Loading Predictive Data") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (control.isLoading) "Computing ephemeris tables..." else "Predictive data unavailable.",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }
            else -> when (selectedTechTab) {
                PredictiveTechniqueTab.PROFECTIONS -> ProfectionTabContent(predictiveData)
                PredictiveTechniqueTab.SOLAR_ARC -> SolarArcTabContent(predictiveData)
                PredictiveTechniqueTab.PROGRESSIONS -> SecondaryProgressionTabContent(predictiveData)
                PredictiveTechniqueTab.RETURNS -> PlanetaryReturnsTabContent(predictiveData)
                PredictiveTechniqueTab.TRANSITS -> TransitsTabContent(predictiveData, control.onDateTimeChange)
                PredictiveTechniqueTab.DIRECTIONS -> PrimaryDirectionsTabContent(predictiveData)
            }
        }
    }
}

@Composable
private fun PredictiveYearControlBar(
    targetYear: Int,
    resolvedAge: Int,
    isLoading: Boolean,
    onYearChange: (Int) -> Unit
) {
    val colors = AstroTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PREDICTIVE EPHEMERIS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = colors.textPrimary
                    )
                    if (isLoading) {
                        CircularProgressIndicator(color = colors.accentPrimary, strokeWidth = 1.8.dp, modifier = Modifier.size(13.dp))
                    }
                }
                Text(
                    text = "Target Year $targetYear · Age $resolvedAge",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    style = TabularMonoStyle
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onYearChange(targetYear - 1) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Previous Year", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                }
                Surface(shape = RoundedCornerShape(4.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
                    Text(
                        text = "$targetYear",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        style = TabularMonoStyle,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = { onYearChange(targetYear + 1) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Next Year", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfectionTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    val prof = data.profection
    AstroPanelCard(
        title = "Annual Profection (${data.targetYear})",
        headerAction = {
            SectionCopyButton("Annual Profection") {
                val occ = if (prof.activeNatalPlanets.isEmpty()) "None" else prof.activeNatalPlanets.joinToString(", ")
                buildString {
                    appendLine("[Annual Profection ${data.targetYear}]")
                    appendLine("- Target Age: ${prof.targetAge}")
                    appendLine("- Profected House: House ${prof.profectedHouse} (${prof.profectedSignName})")
                    appendLine("- Lord of the Year (Time Lord): ${prof.lordOfTheYear}")
                    appendLine("- Natal Occupants in House ${prof.profectedHouse}: $occ")
                }.trimEnd()
            }
        }
    ) {
        CompactMetricGrid(
            items = listOf(
                MetricTileItem("TARGET AGE", "${prof.targetAge} YRS", "${data.targetYear}"),
                MetricTileItem("PROFECTED HOUSE", "H${prof.profectedHouse}", signCode(prof.profectedSignIndex), colors.celestialBlue),
                MetricTileItem("TIME LORD", bodyCode(prof.lordOfTheYear), prof.lordOfTheYear, colors.celestialBlue),
                MetricTileItem(
                    tag = "NATAL OCCUPANTS",
                    primary = if (prof.activeNatalPlanets.isEmpty()) "NONE" else prof.activeNatalPlanets.joinToString(" ") { bodyCode(it) },
                    secondary = "IN H${prof.profectedHouse}"
                )
            ),
            columns = 2
        )
    }
}

internal data class ContactAspectRow(
    val movingText: String,
    val aspectType: String,
    val natalText: String,
    val orb: Double,
    val shortAspectLabel: Boolean = false
)

@Composable
internal fun AstroContactAspectTable(
    movingHeader: String,
    rows: List<ContactAspectRow>,
    emptyMessage: String,
    movingWeight: Float = 1.0f,
    natalWeight: Float = 1.0f,
    natalAlign: TextAlign = TextAlign.Center
) {
    val colors = AstroTheme.colors
    if (rows.isEmpty()) {
        Box(modifier = Modifier.padding(12.dp)) {
            Text(emptyMessage, fontSize = 12.sp, color = colors.textSecondary)
        }
        return
    }
    val cols = listOf(
        TableColSpec(movingHeader, movingWeight, TextAlign.Start, monospace = true),
        TableColSpec("ASPECT", 1.1f, TextAlign.Center, monospace = true),
        TableColSpec("NATAL", natalWeight, natalAlign, monospace = true),
        TableColSpec("ORB", 0.85f, TextAlign.End, monospace = true)
    )
    AstroTableHeader(cols)
    rows.forEachIndexed { idx, r ->
        val aspLabel = if (r.shortAspectLabel) aspectShortCode(r.aspectType) else aspectCode(r.aspectType)
        AstroTableRow(
            columns = cols,
            striped = idx % 2 == 1,
            cells = listOf(
                TableCellData(r.movingText, colors.textPrimary, FontWeight.Bold),
                TableCellData(aspLabel, aspectSemanticColor(r.aspectType, colors), FontWeight.Bold),
                TableCellData(r.natalText, colors.textPrimary, FontWeight.SemiBold),
                TableCellData(formatOrb(r.orb), colors.textSecondary)
            )
        )
    }
}

@Composable
internal fun PredictiveContactsTable(
    movingHeader: String,
    movingPrefix: String,
    contacts: List<PredictiveAspectData>,
    emptyMessage: String
) {
    AstroContactAspectTable(
        movingHeader = movingHeader,
        emptyMessage = emptyMessage,
        rows = contacts.map { c ->
            ContactAspectRow(
                movingText = "$movingPrefix${bodyCode(c.movingBody)}",
                aspectType = c.aspectType,
                natalText = "N·${bodyCode(c.natalBody)}",
                orb = c.orb
            )
        }
    )
}

@Composable
private fun SolarArcTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    val sa = data.solarArc
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroPanelCard(
            title = "Solar Arc Contacts (Orb ≤ 1.0°)",
            subtitle = String.format(Locale.US, "Arc Offset: +%05.2f°", sa.arcDegrees),
            contentPadding = PaddingValues(0.dp),
            headerAction = {
                SectionCopyButton("Solar Arc") {
                    buildString {
                        appendLine(String.format(Locale.US, "[Solar Arc Directions (%d, Offset +%.2f°)]", data.targetYear, sa.arcDegrees))
                        sa.directedPlanets.forEach { p ->
                            appendLine("- SA ${p.name}: ${formatSignAndDeg(p.signIndex, p.signDegree)} (Natal: ${formatLongitudeSignDeg(p.natalLongitude)})")
                        }
                        if (sa.contacts.isNotEmpty()) {
                            appendLine("Contacts (Orb <= 1.0°):")
                            sa.contacts.forEach { c ->
                                appendLine("  * SA ${stripBodyPrefix(c.movingBody)} ${c.aspectType} Natal ${stripBodyPrefix(c.natalBody)} (Orb ${formatOrb(c.orb)})")
                            }
                        }
                    }.trimEnd()
                }
            }
        ) {
            PredictiveContactsTable("SA BODY", "SA ", sa.contacts, "No exact Solar Arc aspects within 1.0° orb.")
        }

        AstroPanelCard(title = "Solar Arc Directed Positions", contentPadding = PaddingValues(0.dp)) {
            val cols = listOf(
                TableColSpec("BODY", 0.9f, TextAlign.Start, monospace = true),
                TableColSpec("NATAL POS", 1.4f, TextAlign.Start, monospace = true),
                TableColSpec("DIRECTED POS", 1.4f, TextAlign.End, monospace = true)
            )
            AstroTableHeader(cols)
            sa.directedPlanets.forEachIndexed { idx, p ->
                AstroTableRow(
                    columns = cols,
                    striped = idx % 2 == 1,
                    cells = listOf(
                        TableCellData(bodyCode(p.name), colors.textPrimary, FontWeight.Bold),
                        TableCellData(formatLongitudeSignDeg(p.natalLongitude), colors.textSecondary),
                        TableCellData(formatSignAndDeg(p.signIndex, p.signDegree), colors.celestialBlue, FontWeight.SemiBold)
                    )
                )
            }
        }
    }
}

private fun formatSecondaryProgressionCopyText(sp: SecondaryProgressionData): String = buildString {
    appendLine("[Secondary Progressions (${sp.progressedDateUtc})]")
    appendLine("- Lunar Phase: ${sp.progressedLunarPhase}")
    sp.planets.forEach { p ->
        val rx = if (p.isRetrograde) " [Rx]" else ""
        appendLine("- Progressed ${p.name}: ${formatSignAndDeg(p.signIndex, p.signDegree)}$rx")
    }
    if (sp.contacts.isNotEmpty()) {
        appendLine("Contacts (Orb <= 1.0°):")
        sp.contacts.forEach { c ->
            appendLine("  * Progressed ${stripBodyPrefix(c.movingBody)} ${c.aspectType} Natal ${stripBodyPrefix(c.natalBody)} (Orb ${formatOrb(c.orb)})")
        }
    }
}.trimEnd()

@Composable
private fun SecondaryProgressionTabContent(data: PredictiveSuiteData) {
    val colors = AstroTheme.colors
    val sp = data.secondaryProgression
    if (sp == null) {
        AstroPanelCard(title = "Secondary Progressions") {
            Text("Secondary progression data unavailable.", fontSize = 12.sp, color = colors.textSecondary)
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AstroPanelCard(
            title = "Secondary Progressions Summary",
            subtitle = "Ephemeris Date: ${sp.progressedDateUtc}",
            headerAction = {
                SectionCopyButton("Secondary Progressions") { formatSecondaryProgressionCopyText(sp) }
            }
        ) {
            CompactMetricGrid(
                items = listOf(
                    MetricTileItem("LUNAR PHASE", sp.progressedLunarPhase.uppercase(Locale.US)),
                    MetricTileItem("ELAPSED SPAN", String.format(Locale.US, "%.2f DAYS", sp.elapsedTropicalYears), "1D = 1YR")
                ),
                columns = 2
            )
        }

        AstroPanelCard(title = "Progressed Planet Positions", contentPadding = PaddingValues(0.dp)) {
            val cols = listOf(
                TableColSpec("BODY", 1.0f, TextAlign.Start, monospace = true),
                TableColSpec("PROGRESSED POS", 1.6f, TextAlign.Start, monospace = true),
                TableColSpec("STATE", 0.9f, TextAlign.End, monospace = true)
            )
            AstroTableHeader(cols)
            sp.planets.forEachIndexed { idx, p ->
                AstroTableRow(
                    columns = cols,
                    striped = idx % 2 == 1,
                    cells = listOf(
                        TableCellData(bodyCode(p.name), colors.textPrimary, FontWeight.Bold),
                        TableCellData(formatSignAndDeg(p.signIndex, p.signDegree), colors.textPrimary),
                        retrogradeStateCell(p.isRetrograde, colors)
                    )
                )
            }
        }

        AstroPanelCard(title = "Progressed-to-Natal Contacts (Orb ≤ 1.0°)", contentPadding = PaddingValues(0.dp)) {
            PredictiveContactsTable("PROG", "P·", sp.contacts, "No active Progressed-to-Natal aspects within 1.0° orb.")
        }
    }
}
