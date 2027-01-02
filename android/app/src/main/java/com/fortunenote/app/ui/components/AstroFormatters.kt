package com.fortunenote.app.ui.components

import androidx.compose.ui.graphics.Color
import com.fortunenote.app.data.VEDIC_RASI_NAMES
import com.fortunenote.app.data.VedicPlanetData
import com.fortunenote.app.data.WESTERN_ZODIAC_SIGNS
import com.fortunenote.app.ui.theme.AstroColorPalette
import java.util.Locale
import kotlin.math.abs

val ZODIAC_CODES = listOf(
    "ARI", "TAU", "GEM", "CAN", "LEO", "VIR",
    "LIB", "SCO", "SAG", "CAP", "AQU", "PIS"
)

fun signCode(index: Int): String = ZODIAC_CODES.getOrElse(((index % 12) + 12) % 12) { "ARI" }

fun signFullName(index: Int): String = WESTERN_ZODIAC_SIGNS.getOrElse(((index % 12) + 12) % 12) { "Aries" }

fun vedicRasiCode(index: Int): String {
    val idx = ((index % 12) + 12) % 12
    return "${VEDIC_RASI_NAMES[idx]} (${ZODIAC_CODES[idx]})"
}

private val BODY_PREFIXES = listOf("Dir ", "Prog ", "Nat ", "Tr ", "SA ", "Return ", "Progressed ")

fun stripBodyPrefix(name: String): String {
    var s = name.trim()
    for (prefix in BODY_PREFIXES) {
        if (s.startsWith(prefix, ignoreCase = true)) {
            s = s.substring(prefix.length).trim()
            break
        }
    }
    return s
}

private val WESTERN_BODY_CODES = mapOf(
    "sun" to "SUN", "surya" to "SUN",
    "moon" to "MON", "chandra" to "MON",
    "mercury" to "MER", "budha" to "MER",
    "venus" to "VEN", "shukra" to "VEN",
    "mars" to "MAR", "mangala" to "MAR", "kuja" to "MAR",
    "jupiter" to "JUP", "guru" to "JUP", "brihaspati" to "JUP",
    "saturn" to "SAT", "shani" to "SAT",
    "uranus" to "URA", "neptune" to "NEP", "pluto" to "PLU",
    "north node" to "NN", "northnode" to "NN", "true node" to "NN", "mean node" to "NN", "rahu" to "NN",
    "south node" to "SN", "southnode" to "SN", "ketu" to "SN",
    "ascendant" to "ASC", "asc" to "ASC", "lagna" to "ASC",
    "midheaven" to "MC", "mc" to "MC",
    "descendant" to "DSC", "dsc" to "DSC",
    "imum coeli" to "IC", "immum coeli" to "IC", "ic" to "IC",
    "part of fortune" to "POF", "lot of fortune" to "POF", "fortune" to "POF",
    "part of spirit" to "POS", "lot of spirit" to "POS", "spirit" to "POS"
)

fun bodyCode(name: String): String {
    val clean = stripBodyPrefix(name)
    return WESTERN_BODY_CODES[clean.lowercase(Locale.US)]
        ?: clean.take(3).uppercase(Locale.US)
}

private val VEDIC_GRAHA_CODES = mapOf(
    "sun" to "SUR", "surya" to "SUR",
    "moon" to "CHA", "chandra" to "CHA",
    "mars" to "MAN", "mangala" to "MAN", "kuja" to "MAN",
    "mercury" to "BUD", "budha" to "BUD",
    "jupiter" to "GUR", "guru" to "GUR",
    "venus" to "SHU", "shukra" to "SHU",
    "saturn" to "SHA", "shani" to "SHA",
    "rahu" to "RAH", "north node" to "RAH", "northnode" to "RAH",
    "ketu" to "KET", "south node" to "KET", "southnode" to "KET",
    "lagna" to "LAG", "ascendant" to "LAG", "asc" to "LAG"
)

fun vedicGrahaCode(name: String): String {
    val clean = stripBodyPrefix(name)
    return VEDIC_GRAHA_CODES[clean.lowercase(Locale.US)] ?: bodyCode(clean)
}

private val ASPECT_FULL_CODES = mapOf(
    "conjunction" to "CNJ 0°", "conj" to "CNJ 0°",
    "sextile" to "SXT 60°", "sext" to "SXT 60°",
    "square" to "SQR 90°", "sqr" to "SQR 90°",
    "trine" to "TRI 120°", "tri" to "TRI 120°",
    "opposition" to "OPP 180°", "opp" to "OPP 180°",
    "quincunx" to "QNX 150°", "inconjunct" to "QNX 150°",
    "semisextile" to "SSX 30°",
    "semisquare" to "SSQ 45°",
    "sesquiquadrate" to "SES 135°"
)

private val ASPECT_SHORT_CODES = mapOf(
    "conjunction" to "CNJ", "conj" to "CNJ",
    "sextile" to "SXT", "sext" to "SXT",
    "square" to "SQR", "sqr" to "SQR",
    "trine" to "TRI", "tri" to "TRI",
    "opposition" to "OPP", "opp" to "OPP"
)

fun aspectCode(aspectType: String, isConverse: Boolean = false): String {
    val baseLower = aspectType.trim().lowercase(Locale.US)
    val code = ASPECT_FULL_CODES[baseLower] ?: baseLower.take(7).uppercase(Locale.US)
    return if (isConverse) "$code (C)" else code
}

fun aspectShortCode(aspectType: String, isConverse: Boolean = false): String {
    val baseLower = aspectType.trim().lowercase(Locale.US)
    val code = ASPECT_SHORT_CODES[baseLower] ?: baseLower.take(3).uppercase(Locale.US)
    return if (isConverse) "$code (C)" else code
}

fun isHardAspect(aspectType: String): Boolean {
    val lower = aspectType.trim().lowercase(Locale.US)
    return lower.contains("square") || lower.contains("opposition")
}

fun isSoftAspect(aspectType: String): Boolean {
    val lower = aspectType.trim().lowercase(Locale.US)
    return lower.contains("trine") || lower.contains("sextile")
}

fun aspectSemanticColor(aspectType: String, colors: AstroColorPalette): Color = when {
    isHardAspect(aspectType) -> colors.crimsonAlert
    isSoftAspect(aspectType) -> colors.celestialBlue
    else -> colors.textPrimary
}

fun formatDegMin(degInSign: Double): String {
    val normalized = ((degInSign % 30.0) + 30.0) % 30.0
    val totalMinutes = kotlin.math.round(normalized * 60.0).toInt().coerceIn(0, 1799)
    val d = totalMinutes / 60
    val m = totalMinutes % 60
    return String.format(Locale.US, "%02d°%02d'", d, m)
}

fun formatLongitudeSignDeg(longitude: Double): String {
    val norm = ((longitude % 360.0) + 360.0) % 360.0
    val totalMinutes = kotlin.math.round(norm * 60.0).toInt() % (360 * 60)
    val signIdx = (totalMinutes / (30 * 60)) % 12
    val remMin = totalMinutes % (30 * 60)
    return String.format(Locale.US, "%s %02d°%02d'", signCode(signIdx), remMin / 60, remMin % 60)
}

fun formatSignAndDeg(signIndex: Int, degInSign: Double): String {
    val baseSign = ((signIndex % 12) + 12) % 12
    val normDeg = ((degInSign % 30.0) + 30.0) % 30.0
    return formatLongitudeSignDeg(baseSign * 30.0 + normDeg)
}

fun formatOrb(orb: Double): String = String.format(Locale.US, "%04.2f°", abs(orb))

fun formatSignedScore(score: Int): String = when {
    score > 0 -> String.format(Locale.US, "+%d", score)
    score < 0 -> String.format(Locale.US, "%d", score)
    else -> "0"
}

data class VedicGrahaStatusDisplay(
    val tag: String,
    val color: Color
)

private val VEDIC_DIGNITY_CODES = mapOf(
    "Exalted" to "EXLT",
    "Moolatrikona" to "MOOL",
    "Own Sign" to "OWN",
    "OwnSign" to "OWN",
    "Great Friend" to "GFRN",
    "Friend" to "FRND",
    "Enemy" to "ENMY",
    "Great Enemy" to "GENM",
    "Debilitated" to "DEBL"
)

private val POSITIVE_VEDIC_DIGNITIES = setOf("Exalted", "Moolatrikona", "Own Sign", "OwnSign")

fun formatVedicGrahaStatus(planet: VedicPlanetData, colors: AstroColorPalette): VedicGrahaStatusDisplay {
    val isUnimpairedCombust = planet.combustion.contains("Unimpaired", ignoreCase = true)
    val combustionTag = when {
        planet.combustion == "None" || planet.combustion.isBlank() -> null
        planet.combustion == "DeeplyCombust" -> "DCMB"
        isUnimpairedCombust -> "CMB·U"
        else -> "CMB"
    }
    val tag = buildList {
        if (planet.dignity.isNotBlank() && planet.dignity != "Neutral") {
            add(VEDIC_DIGNITY_CODES[planet.dignity] ?: planet.dignity.take(4).trim().uppercase(Locale.US))
        }
        if (combustionTag != null) add(combustionTag)
        if (planet.isRetrograde && planet.name != "Rahu" && planet.name != "Ketu") add("RX")
    }.joinToString("·").ifEmpty { "NORM" }

    val color = when {
        planet.dignity in POSITIVE_VEDIC_DIGNITIES -> colors.celestialBlue
        planet.dignity == "Debilitated" || planet.combustion == "Combust" || planet.combustion == "DeeplyCombust" -> colors.crimsonAlert
        isUnimpairedCombust -> colors.sajuSlate
        else -> colors.textSecondary
    }
    return VedicGrahaStatusDisplay(tag, color)
}
