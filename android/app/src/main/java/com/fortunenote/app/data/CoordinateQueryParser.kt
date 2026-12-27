package com.fortunenote.app.data

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs

@Serializable
data class CachedLocation(
    val query: String,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)

private const val KR_COUNTRY_PREFIX = "대한민국 "

fun isValidCoordinate(lat: Double, lon: Double): Boolean =
    lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

fun normalizeLocationAddressLine(raw: String): String =
    raw.trim().removePrefix(KR_COUNTRY_PREFIX).trim()

object CoordinateQueryParser {
    private val DECIMAL_COORD_REGEX = Regex(
        """^\s*\(?\s*(?:위도|lat(?:itude)?)?\s*([NSns])?\s*([+-]?\d{1,2}(?:\.\d+)?)\s*°?\s*([NSns])?\s*[,/\s]+\s*(?:경도|lon(?:gitude)?|lng)?\s*([EWew])?\s*([+-]?\d{1,3}(?:\.\d+)?)\s*°?\s*([EWew])?\s*\)?\s*$"""
    )

    private val DMS_COORD_REGEX = Regex(
        """^\s*([NSns])?\s*(\d{1,2})\s*[°d]\s*(\d{1,2})\s*['′m]\s*(?:(\d{1,2}(?:\.\d+)?)\s*["″s]?)?\s*([NSns])?\s*[,/\s]+\s*([EWew])?\s*(\d{1,3})\s*[°d]\s*(\d{1,2})\s*['′m]\s*(?:(\d{1,2}(?:\.\d+)?)\s*["″s]?)?\s*([EWew])?\s*$"""
    )

    fun parse(raw: String, labelTemplate: String = "%.4f°, %.4f°"): CachedLocation? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return parseDms(trimmed, labelTemplate) ?: parseDecimal(trimmed, labelTemplate)
    }

    private fun parseDms(trimmed: String, labelTemplate: String): CachedLocation? {
        val m = DMS_COORD_REGEX.matchEntire(trimmed) ?: return null
        val latHem = (m.groupValues[1].ifEmpty { m.groupValues[5] }).uppercase(Locale.US)
        val latDeg = m.groupValues[2].toDoubleOrNull() ?: return null
        val latMin = m.groupValues[3].toDoubleOrNull() ?: return null
        val latSec = m.groupValues[4].toDoubleOrNull() ?: 0.0

        val lonHem = (m.groupValues[6].ifEmpty { m.groupValues[10] }).uppercase(Locale.US)
        val lonDeg = m.groupValues[7].toDoubleOrNull() ?: return null
        val lonMin = m.groupValues[8].toDoubleOrNull() ?: return null
        val lonSec = m.groupValues[9].toDoubleOrNull() ?: 0.0

        if (latMin >= 60.0 || latSec >= 60.0 || lonMin >= 60.0 || lonSec >= 60.0) return null

        var lat = latDeg + latMin / 60.0 + latSec / 3600.0
        var lon = lonDeg + lonMin / 60.0 + lonSec / 3600.0
        if (latHem == "S") lat = -lat
        if (lonHem == "W") lon = -lon

        return buildLocationIfValid(trimmed, lat, lon, labelTemplate)
    }

    private fun parseDecimal(trimmed: String, labelTemplate: String): CachedLocation? {
        val m = DECIMAL_COORD_REGEX.matchEntire(trimmed) ?: return null
        val latHem = (m.groupValues[1].ifEmpty { m.groupValues[3] }).uppercase(Locale.US)
        val rawLat = m.groupValues[2].toDoubleOrNull() ?: return null
        val lonHem = (m.groupValues[4].ifEmpty { m.groupValues[6] }).uppercase(Locale.US)
        val rawLon = m.groupValues[5].toDoubleOrNull() ?: return null

        val lat = when (latHem) {
            "S" -> -abs(rawLat)
            "N" -> abs(rawLat)
            else -> rawLat
        }
        val lon = when (lonHem) {
            "W" -> -abs(rawLon)
            "E" -> abs(rawLon)
            else -> rawLon
        }
        return buildLocationIfValid(trimmed, lat, lon, labelTemplate)
    }

    private fun buildLocationIfValid(
        query: String,
        lat: Double,
        lon: Double,
        labelTemplate: String
    ): CachedLocation? {
        if (!isValidCoordinate(lat, lon)) return null
        return CachedLocation(
            query = query,
            displayName = String.format(Locale.US, labelTemplate, lat, lon),
            latitude = lat,
            longitude = lon,
            timestamp = System.currentTimeMillis()
        )
    }
}
