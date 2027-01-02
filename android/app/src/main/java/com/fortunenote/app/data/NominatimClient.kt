package com.fortunenote.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class NominatimClient(
    versionName: String
) : OnlineLocationProvider {
    private val userAgent = "FortuneNoteAndroid/$versionName (offline-astrology-ephemeris)"
    private val json = Json { ignoreUnknownKeys = true }
    private val rateLimitMutex = Mutex()
    private var lastRequestMs: Long = 0L

    override suspend fun search(query: String): Result<List<CachedLocation>> {
        return try {
            throttle()
            val encoded = URLEncoder.encode(query, "UTF-8")
            val langTag = Locale.getDefault().language.ifBlank { "en" }
            val url = URL("$BASE_URL?format=jsonv2&addressdetails=1&limit=8&accept-language=$langTag,en&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "$langTag,en;q=0.7")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return Result.failure(IllegalStateException("Nominatim HTTP $code"))
                }
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val array: JsonArray = json.parseToJsonElement(body).jsonArray
                val now = System.currentTimeMillis()
                val parsed = array.mapNotNull { elem -> parseResultItem(query, elem.jsonObject, now) }
                Result.success(parsed)
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun throttle() {
        rateLimitMutex.withLock {
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestMs
            if (elapsed in 0 until MIN_INTERVAL_MS) {
                delay(MIN_INTERVAL_MS - elapsed)
            }
            lastRequestMs = System.currentTimeMillis()
        }
    }

    private fun parseResultItem(query: String, obj: JsonObject, now: Long): CachedLocation? {
        val lat = obj["lat"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return null
        val lon = obj["lon"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return null
        if (!isValidCoordinate(lat, lon)) return null
        val displayName = formatDisplayName(obj)
        if (displayName.isBlank()) return null
        return CachedLocation(query = query, displayName = displayName, latitude = lat, longitude = lon, timestamp = now)
    }

    private fun formatDisplayName(obj: JsonObject): String {
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val address = obj["address"] as? JsonObject
        if (address != null) {
            val countryCode = address["country_code"]?.jsonPrimitive?.contentOrNull?.lowercase(Locale.ROOT).orEmpty()
            val keys = if (countryCode == "kr") KR_ADMIN_KEYS else GLOBAL_ADMIN_KEYS
            val adminParts = keys
                .mapNotNull { key -> address[key]?.jsonPrimitive?.contentOrNull?.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            if (name.isNotEmpty()) {
                val filtered = adminParts.filterNot { it.equals(name, ignoreCase = true) }
                return if (filtered.isNotEmpty()) "$name (${filtered.joinToString(" ")})" else name
            }
            if (adminParts.isNotEmpty()) return adminParts.joinToString(" ")
        }
        return normalizeLocationAddressLine(obj["display_name"]?.jsonPrimitive?.contentOrNull.orEmpty())
    }

    companion object {
        private const val BASE_URL = "https://nominatim.openstreetmap.org/search"
        private const val MIN_INTERVAL_MS = 1100L
        private val KR_ADMIN_KEYS = listOf(
            "province", "state", "city", "county", "borough",
            "city_district", "suburb", "town", "quarter", "village", "neighbourhood"
        )
        private val GLOBAL_ADMIN_KEYS = listOf("country", "state", "city", "town", "county")
    }
}
