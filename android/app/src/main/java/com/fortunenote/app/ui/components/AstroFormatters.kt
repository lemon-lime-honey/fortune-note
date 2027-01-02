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

private data class GrahaAliasSpec(
    val westernCode: String,
    val vedicCode: String,
    val aliases: List<String>
)

private val SHARED_GRAHA_SPECS = listOf(
    GrahaAliasSpec("SUN", "SUR", listOf("sun", "surya")),
    GrahaAliasSpec("MON", "CHA", listOf("moon", "chandra")),
    GrahaAliasSpec("MER", "BUD", listOf("mercury", "budha")),
    GrahaAliasSpec("VEN", "SHU", listOf("venus", "shukra")),
    GrahaAliasSpec("MAR", "MAN", listOf("mars", "mangala", "kuja")),
    GrahaAliasSpec("JUP", "GUR", listOf("jupiter", "guru", "brihaspati")),
    GrahaAliasSpec("SAT", "SHA", listOf("saturn", "shani")),
    GrahaAliasSpec("NN", "RAH", listOf("north node", "northnode", "true node", "mean node", "rahu")),
    GrahaAliasSpec("SN", "KET", listOf("south node", "southnode", "ketu")),
    GrahaAliasSpec("ASC", "LAG", listOf("ascendant", "asc", "lagna"))
)

private val WESTERN_BODY_CODES: Map<String, String> = buildMap {
    SHARED_GRAHA_SPECS.forEach { spec -> spec.aliases.forEach { put(it, spec.westernCode) } }
    put("uranus", "URA")
    put("neptune", "NEP")
    put("pluto", "PLU")
    put("midheaven", "MC")
    put("mc", "MC")
    put("descendant", "DSC")
    put("dsc", "DSC")
    put("imum coeli", "IC")
    put("immum coeli", "IC")
    put("ic", "IC")
    put("part of fortune", "POF")
    put("lot of fortune", "POF")
    put("fortune", "POF")
    put("part of spirit", "POS")
    put("lot of spirit", "POS")
    put("spirit", "POS")
}

fun bodyCode(name: String): String {
    val clean = stripBodyPrefix(name)
    return WESTERN_BODY_CODES[clean.lowercase(Locale.US)]
        ?: clean.take(3).uppercase(Locale.US)
}

private val VEDIC_GRAHA_CODES: Map<String, String> = buildMap {
    SHARED_GRAHA_SPECS.forEach { spec -> spec.aliases.forEach { put(it, spec.vedicCode) } }
}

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

fun formatSignAndDeg(signIndex: Int, degInSign: Double): String =
    "${signCode(signIndex)} ${formatDegMin(degInSign)}"

fun formatLongitudeSignDeg(longitude: Double): String {
    var norm = ((longitude % 360.0) + 360.0) % 360.0
    if (360.0 - norm < 1e-12) norm = 0.0
    val signIdx = (norm / 30.0).toInt().coerceIn(0, 11)
    val degInSign = (norm - signIdx * 30.0).coerceIn(0.0, 30.0 - 1e-12)
    return formatSignAndDeg(signIdx, degInSign)
}

fun formatOrb(orb: Double): String = String.format(Locale.US, "%04.2f°", abs(orb))

fun formatSignedScore(score: Int): String = when {
    score > 0 -> String.format(Locale.US, "+%d", score)
    score < 0 -> String.format(Locale.US, "%d", score)
    else -> "0"
}

fun formatEventTimestamp(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
    second: Double
): String = String.format(
    Locale.US,
    "%04d-%02d-%02d %02d:%02d:%02d",
    year,
    month,
    day,
    hour,
    minute,
    second.toInt()
)

fun formatVedicLagnaSummary(lagnaSign: Int, lagnaSidereal: Double): String =
    "${vedicRasiCode(lagnaSign)} ${formatDegMin(lagnaSidereal)}"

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
