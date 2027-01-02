package com.fortunenote.app.data

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

class BundledLocationSeedSource(
    private val appContext: Context
) : LocationSeedDataSource {
    private val lock = Any()
    private var cachedSeeds: List<CachedLocation>? = null

    override fun defaultFeaturedSeeds(): List<CachedLocation> = FALLBACK_DEFAULT_SEEDS

    override fun loadAllSeeds(): List<CachedLocation> = synchronized(lock) {
        cachedSeeds?.let { return it }
        val loaded = mutableListOf<CachedLocation>()
        try {
            appContext.assets.open(SEED_ASSET_NAME).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    var isHeader = true
                    reader.forEachLine { line ->
                        if (isHeader) {
                            isHeader = false
                            return@forEachLine
                        }
                        if (line.isBlank()) return@forEachLine
                        val parts = parseCsvLine(line)
                        if (parts.size >= 4) {
                            val lat = parts[2].toDoubleOrNull()
                            val lon = parts[3].toDoubleOrNull()
                            if (lat != null && lon != null && isValidCoordinate(lat, lon)) {
                                loaded.add(
                                    CachedLocation(
                                        query = parts[0],
                                        displayName = parts[1],
                                        latitude = lat,
                                        longitude = lon,
                                        timestamp = 0L
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back to default featured seeds if asset is unavailable
        }
        val result = if (loaded.isNotEmpty()) loaded else FALLBACK_DEFAULT_SEEDS
        cachedSeeds = result
        return result
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = ArrayList<String>(4)
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    companion object {
        private const val SEED_ASSET_NAME = "locations_seed.csv"

        private val FALLBACK_DEFAULT_SEEDS = listOf(
            CachedLocation("서울", "서울특별시", 37.5665, 126.9780, 0L),
            CachedLocation("부산", "부산광역시", 35.1796, 129.0756, 0L),
            CachedLocation("대구", "대구광역시", 35.8714, 128.6014, 0L),
            CachedLocation("인천", "인천광역시", 37.4563, 126.7052, 0L),
            CachedLocation("광주", "광주광역시", 35.1595, 126.8526, 0L),
            CachedLocation("대전", "대전광역시", 36.3504, 127.3845, 0L),
            CachedLocation("울산", "울산광역시", 35.5384, 129.3114, 0L),
            CachedLocation("세종", "세종특별자치시", 36.4800, 127.2890, 0L),
            CachedLocation("수원", "경기도 수원시", 37.2636, 127.0286, 0L),
            CachedLocation("성남", "경기도 성남시", 37.4200, 127.1268, 0L),
            CachedLocation("고양", "경기도 고양시", 37.6584, 126.8320, 0L),
            CachedLocation("용인", "경기도 용인시", 37.2411, 127.1776, 0L),
            CachedLocation("청주", "충청북도 청주시", 36.6424, 127.4890, 0L),
            CachedLocation("천안", "충청남도 천안시", 36.8151, 127.1139, 0L),
            CachedLocation("전주", "전북특별자치도 전주시", 35.8242, 127.1480, 0L),
            CachedLocation("포항", "경상북도 포항시", 36.0190, 129.3435, 0L),
            CachedLocation("창원", "경상남도 창원시", 35.2280, 128.6811, 0L),
            CachedLocation("제주", "제주특별자치도 제주시", 33.4996, 126.5312, 0L)
        )
    }
}
