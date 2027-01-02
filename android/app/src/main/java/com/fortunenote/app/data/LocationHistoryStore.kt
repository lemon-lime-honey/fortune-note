package com.fortunenote.app.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

class LocationHistoryStore(
    private val appContext: Context
) : LocationHistoryDataSource {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val lock = Any()
    private var historyMap: MutableMap<String, CachedLocation>? = null

    override fun listAll(): List<CachedLocation> = synchronized(lock) {
        ensureLoaded().values.toList()
    }

    override fun putAll(items: List<CachedLocation>) {
        val validItems = items.filter { isValidCoordinate(it.latitude, it.longitude) && it.displayName.isNotBlank() }
        if (validItems.isEmpty()) return
        synchronized(lock) {
            val map = ensureLoaded()
            for (item in validItems) {
                map[cacheKey(item.displayName, item.latitude, item.longitude)] = item
            }
            persist(map.values.toList())
        }
    }

    private fun ensureLoaded(): MutableMap<String, CachedLocation> {
        historyMap?.let { return it }
        val file = File(appContext.filesDir, FILE_NAME)
        val map = mutableMapOf<String, CachedLocation>()
        if (file.exists()) {
            try {
                val list = json.decodeFromString<List<CachedLocation>>(file.readText())
                for (item in list) {
                    if (isValidCoordinate(item.latitude, item.longitude)) {
                        map[cacheKey(item.displayName, item.latitude, item.longitude)] = item
                    }
                }
            } catch (_: Exception) {
                // Corrupt cache file; reset gracefully
            }
        }
        historyMap = map
        return map
    }

    private fun persist(list: List<CachedLocation>) {
        try {
            File(appContext.filesDir, FILE_NAME).writeText(
                json.encodeToString(ListSerializer(CachedLocation.serializer()), list)
            )
        } catch (_: Exception) {
        }
    }

    private fun cacheKey(displayName: String, lat: Double, lon: Double): String =
        "${displayName.trim().lowercase(Locale.ROOT)}|${String.format(Locale.US, "%.4f", lat)}|${String.format(Locale.US, "%.4f", lon)}"

    companion object {
        private const val FILE_NAME = "geocoding_cache.json"
    }
}
