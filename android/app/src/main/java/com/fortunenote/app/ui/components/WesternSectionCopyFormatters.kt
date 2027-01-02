package com.fortunenote.app.ui.components

import com.fortunenote.app.data.ArabicPartData
import com.fortunenote.app.data.HellenisticData
import com.fortunenote.app.data.PlanetDignityData
import com.fortunenote.app.data.PlanetaryReturnData
import com.fortunenote.app.data.PredictiveAspectData
import com.fortunenote.app.data.PredictiveSuiteData
import com.fortunenote.app.data.SecondaryProgressionData
import com.fortunenote.app.data.TraditionalAspectData
import com.fortunenote.app.data.WesternChartData
import java.util.Locale

fun formatAspectMotionTag(isApplying: Boolean, isPartile: Boolean): String =
    (if (isApplying) "APP" else "SEP") + if (isPartile) "·PRT" else ""

fun formatWesternPlacementsCopyText(w: WesternChartData): String = buildString {
    appendLine("ASC: ${formatLongitudeSignDeg(w.ascendant)} | MC: ${formatLongitudeSignDeg(w.midheaven)}")
    w.planets.forEach { p ->
        val rxSuffix = if (p.isRetrograde) " Rx" else ""
        appendLine("${bodyCode(p.name)}: ${formatSignAndDeg(p.signIndex, p.signDegree)} (H${p.houseNumber})$rxSuffix")
    }
    w.nodes.forEach { n ->
        appendLine("${bodyCode(n.name)}: ${formatSignAndDeg(n.signIndex, n.signDegree)} (H${n.houseNumber})")
    }
}.trimEnd()

fun formatWesternAspectsCopyText(
    w: WesternChartData,
    tradAspects: List<TraditionalAspectData>
): String = if (tradAspects.isNotEmpty()) {
    tradAspects.joinToString("\n") { a ->
        val motionTag = formatAspectMotionTag(a.isApplying, a.isPartile)
        "${bodyCode(a.planet1)} ${aspectShortCode(a.aspectType)} ${bodyCode(a.planet2)} (Orb ${formatOrb(a.orb)}, $motionTag)"
    }
} else {
    w.aspects.joinToString("\n") { a ->
        "${bodyCode(a.planet1)} ${aspectShortCode(a.aspectType)} ${bodyCode(a.planet2)} (Orb ${formatOrb(a.orb)})"
    }
}

internal fun formatMedievalDignitiesCopyText(dignities: List<PlanetDignityData>): String = buildString {
    appendLine("[Essential & Accidental Dignities]")
    dignities.forEach { d ->
        appendLine(
            "${bodyCode(d.planet)} (${formatSignAndDeg(d.signIndex, d.signDegree)}, H${d.houseNumber}): " +
                "Ess ${formatSignedScore(d.essentialScore)}, Acc ${formatSignedScore(d.accidentalScore)}, Total ${formatSignedScore(d.totalLillyScore)}"
        )
    }
}.trimEnd()

internal fun formatArabicLotsCopyText(
    label: String,
    rulerColumnHeader: String,
    lots: List<ArabicPartData>
): String = buildString {
    appendLine("[$label]")
    lots.forEach { lot ->
        appendLine(
            "${lot.name}: ${formatSignAndDeg(lot.signIndex, lot.signDegree)} " +
                "(H${lot.houseNumber}, $rulerColumnHeader: ${bodyCode(lot.ruler)})"
        )
    }
}.trimEnd()

internal fun formatHellenisticAnglesCopyText(h: HellenisticData): String =
    "ASC: ${formatSignAndDeg(h.angles.ascendantSign, h.angles.ascendantDegree)} (H1) | " +
        "MC: ${formatSignAndDeg(h.angles.midheavenSign, h.angles.midheavenDegree)} (H${h.angles.midheavenHouse})"

internal fun formatHellenisticConditionsCopyText(h: HellenisticData): String = buildString {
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

internal fun formatProfectionCopyText(data: PredictiveSuiteData): String {
    val prof = data.profection
    val occ = if (prof.activeNatalPlanets.isEmpty()) "None" else prof.activeNatalPlanets.joinToString(", ")
    return buildString {
        appendLine("[Annual Profection ${data.targetYear}]")
        appendLine("- Target Age: ${prof.targetAge}")
        appendLine("- Profected House: House ${prof.profectedHouse} (${prof.profectedSignName})")
        appendLine("- Lord of the Year (Time Lord): ${prof.lordOfTheYear}")
        appendLine("- Natal Occupants in House ${prof.profectedHouse}: $occ")
    }.trimEnd()
}

private fun StringBuilder.appendPredictiveContactsCopyBlock(
    movingPrefix: String,
    contacts: List<PredictiveAspectData>
) {
    if (contacts.isEmpty()) return
    appendLine("Contacts (Orb <= 1.0°):")
    contacts.forEach { c ->
        appendLine(
            "  * $movingPrefix ${stripBodyPrefix(c.movingBody)} ${c.aspectType} " +
                "Natal ${stripBodyPrefix(c.natalBody)} (Orb ${formatOrb(c.orb)})"
        )
    }
}

internal fun formatSolarArcCopyText(data: PredictiveSuiteData): String {
    val sa = data.solarArc
    return buildString {
        appendLine(String.format(Locale.US, "[Solar Arc Directions (%d, Offset +%.2f°)]", data.targetYear, sa.arcDegrees))
        sa.directedPlanets.forEach { p ->
            appendLine("- SA ${p.name}: ${formatSignAndDeg(p.signIndex, p.signDegree)} (Natal: ${formatLongitudeSignDeg(p.natalLongitude)})")
        }
        appendPredictiveContactsCopyBlock("SA", sa.contacts)
    }.trimEnd()
}

internal fun formatSecondaryProgressionCopyText(sp: SecondaryProgressionData): String = buildString {
    appendLine("[Secondary Progressions (${sp.progressedDateUtc})]")
    appendLine("- Lunar Phase: ${sp.progressedLunarPhase}")
    sp.planets.forEach { p ->
        val rx = if (p.isRetrograde) " [Rx]" else ""
        appendLine("- Progressed ${p.name}: ${formatSignAndDeg(p.signIndex, p.signDegree)}$rx")
    }
    appendPredictiveContactsCopyBlock("Progressed", sp.contacts)
}.trimEnd()

internal fun formatPlanetaryReturnCopyText(ret: PlanetaryReturnData): String = buildString {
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

internal fun formatActiveTransitsCopyText(
    data: PredictiveSuiteData,
    timestampStr: String
): String = buildString {
    appendLine("[Active Transits ($timestampStr)]")
    if (data.transits.isEmpty()) {
        appendLine("No active major transits within 2.0° orb.")
    } else {
        data.transits.forEach { t ->
            appendLine(
                "- Transit ${t.transitingPlanet} (${formatLongitudeSignDeg(t.transitingLongitude)}) " +
                    "${t.aspectType} Natal ${t.natalPlanet} (${formatLongitudeSignDeg(t.natalLongitude)}) " +
                    "(Orb ${formatOrb(t.orb)})"
            )
        }
    }
}.trimEnd()

internal fun formatPrimaryDirectionsCopyText(data: PredictiveSuiteData): String = buildString {
    appendLine("[Primary Directions (Naibod Key, Target Year ${data.targetYear})]")
    if (data.primaryDirections.isEmpty()) {
        appendLine("No Primary Directions hits in current window.")
    } else {
        data.primaryDirections.forEach { pd ->
            val aspLabel = if (pd.isConverse) "${pd.aspectType} (Converse)" else pd.aspectType
            appendLine(
                String.format(
                    Locale.US,
                    "- %s %s %s (Arc %.2f°, Age %.1fY)",
                    pd.promittor,
                    aspLabel,
                    pd.significator,
                    pd.directionArcDeg,
                    pd.realizationAge
                )
            )
        }
    }
}.trimEnd()
