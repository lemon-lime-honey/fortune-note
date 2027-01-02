package com.fortunenote.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

interface LocationSeedDataSource {
    fun defaultFeaturedSeeds(): List<CachedLocation>
    fun loadAllSeeds(): List<CachedLocation>
}

interface LocationHistoryDataSource {
    fun listAll(): List<CachedLocation>
    fun putAll(items: List<CachedLocation>)
}

fun interface OnlineLocationProvider {
    suspend fun search(query: String): Result<List<CachedLocation>>
}

interface LocationSearcher {
    fun searchLocal(query: String, directCoordLabelTemplate: String = "%.4f°, %.4f°"): List<CachedLocation>
    suspend fun searchOnline(
        query: String,
        directCoordLabelTemplate: String = "%.4f°, %.4f°"
    ): Result<List<CachedLocation>>
    fun mergeLocations(primary: List<CachedLocation>, secondary: List<CachedLocation>): List<CachedLocation>
}

class LocationSearchRepository(
    private val seedSource: LocationSeedDataSource,
    private val historyStore: LocationHistoryDataSource,
    private val onlineProviders: List<OnlineLocationProvider>
) : LocationSearcher {

    constructor(
        seedSource: LocationSeedDataSource,
        historyStore: LocationHistoryDataSource,
        nominatimClient: OnlineLocationProvider,
        geocoderDataSource: OnlineLocationProvider
    ) : this(
        seedSource = seedSource,
        historyStore = historyStore,
        onlineProviders = listOf(nominatimClient, geocoderDataSource)
    )

    override fun searchLocal(query: String, directCoordLabelTemplate: String): List<CachedLocation> {
        val trimmed = query.trim()
        val parsedCoord = CoordinateQueryParser.parse(trimmed, directCoordLabelTemplate)
        val history = historyStore.listAll()

        if (trimmed.isEmpty()) {
            val recent = history.sortedByDescending { it.timestamp }
            return mergeLocations(recent, seedSource.defaultFeaturedSeeds()).take(MAX_LOCAL_RESULTS)
        }

        val seeds = seedSource.loadAllSeeds()
        val qLower = trimmed.lowercase(Locale.ROOT)
        val tokens = qLower.split(Regex("\\s+")).filter { it.isNotEmpty() }

        val matchedHistory = history.filter { matchesTokens(it, tokens) }.map { it to scoreMatch(it, qLower, true) }
        val matchedSeeds = seeds.filter { matchesTokens(it, tokens) }.map { it to scoreMatch(it, qLower, false) }

        val ranked = (matchedHistory + matchedSeeds)
            .sortedWith(
                compareBy<Pair<CachedLocation, Int>> { it.second }
                    .thenByDescending { it.first.timestamp }
                    .thenBy { it.first.displayName.length }
            )
            .map { it.first }

        return mergeLocations(
            primary = parsedCoord?.let { listOf(it) } ?: emptyList(),
            secondary = ranked
        ).take(MAX_LOCAL_RESULTS)
    }

    override suspend fun searchOnline(
        query: String,
        directCoordLabelTemplate: String
    ): Result<List<CachedLocation>> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext Result.success(emptyList())

        CoordinateQueryParser.parse(q, directCoordLabelTemplate)?.let { coordLoc ->
            return@withContext Result.success(listOf(coordLoc))
        }

        if (onlineProviders.isEmpty()) return@withContext Result.success(emptyList())

        coroutineScope {
            val results = onlineProviders.map { provider -> async { provider.search(q) } }.awaitAll()
            val merged = results.fold(emptyList<CachedLocation>()) { acc, res ->
                mergeLocations(acc, res.getOrDefault(emptyList()))
            }

            if (merged.isNotEmpty()) {
                historyStore.putAll(merged)
                return@coroutineScope Result.success(merged)
            }
            if (results.all { it.isFailure }) {
                val err = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                    ?: IllegalStateException("Online location search failed")
                return@coroutineScope Result.failure(err)
            }
            Result.success(emptyList())
        }
    }

    override fun mergeLocations(
        primary: List<CachedLocation>,
        secondary: List<CachedLocation>
    ): List<CachedLocation> {
        val result = mutableListOf<CachedLocation>()
        for (candidate in primary + secondary) {
            if (!isValidCoordinate(candidate.latitude, candidate.longitude)) continue
            val isDuplicate = result.any { existing -> isSamePlace(existing, candidate) }
            if (!isDuplicate) result.add(candidate)
        }
        return result
    }

    private fun matchesTokens(item: CachedLocation, tokens: List<String>): Boolean {
        val disp = item.displayName.lowercase(Locale.ROOT)
        val kw = item.query.lowercase(Locale.ROOT)
        return tokens.all { tok -> disp.contains(tok) || kw.contains(tok) }
    }

    private fun scoreMatch(item: CachedLocation, qLower: String, isHistory: Boolean): Int {
        val disp = item.displayName.lowercase(Locale.ROOT)
        val kw = item.query.lowercase(Locale.ROOT)
        val primaryLabel = disp.substringBefore(" (").trim()
        return when {
            primaryLabel == qLower -> 0
            disp == qLower -> 1
            primaryLabel.startsWith(qLower) -> 2
            isHistory -> 3
            disp.contains(qLower) -> 4
            kw.startsWith(qLower) -> 5
            else -> 6
        }
    }

    private fun isSamePlace(existing: CachedLocation, candidate: CachedLocation): Boolean {
        val sameCoords = abs(existing.latitude - candidate.latitude) < DEDUP_EPSILON_DEG &&
            abs(existing.longitude - candidate.longitude) < DEDUP_EPSILON_DEG
        if (!sameCoords) return false
        val existingBase = existing.displayName.substringBefore(" (").trim().lowercase(Locale.ROOT)
        val candBase = candidate.displayName.substringBefore(" (").trim().lowercase(Locale.ROOT)
        val sameName = existingBase == candBase || existing.displayName.equals(candidate.displayName, ignoreCase = true)
        return sameName || existingBase.contains(candBase) || candBase.contains(existingBase)
    }

    companion object {
        private const val DEDUP_EPSILON_DEG = 0.002
        private const val MAX_LOCAL_RESULTS = 80
    }
}
