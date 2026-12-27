package com.fortunexample.note.data

import uniffi.fortune_backend.FfiAntardashaPeriod
import uniffi.fortune_backend.FfiBhinnaAshtakavargaRow
import uniffi.fortune_backend.FfiDashaPeriod
import uniffi.fortune_backend.FfiVargaChart
import uniffi.fortune_backend.FfiVargaDefinition
import uniffi.fortune_backend.FfiVargaPlacement
import uniffi.fortune_backend.FfiVedicArudhaPada
import uniffi.fortune_backend.FfiVedicAshtakavarga
import uniffi.fortune_backend.FfiVedicChart
import uniffi.fortune_backend.FfiVedicDrishti
import uniffi.fortune_backend.FfiVedicKaraka
import uniffi.fortune_backend.FfiVedicPanchanga
import uniffi.fortune_backend.FfiVedicPlanet
import uniffi.fortune_backend.fortuneVargaDefinitions
import uniffi.fortune_backend.fortuneVedicRashiNames

typealias VedicPlanetData = FfiVedicPlanet
typealias VedicKarakaData = FfiVedicKaraka
typealias VedicDrishtiData = FfiVedicDrishti
typealias VedicArudhaPadaData = FfiVedicArudhaPada
typealias BhinnaAshtakavargaRowData = FfiBhinnaAshtakavargaRow
typealias VedicAshtakavargaData = FfiVedicAshtakavarga
typealias VedicPanchangaData = FfiVedicPanchanga
typealias VargaPlacementData = FfiVargaPlacement
typealias VargaChartData = FfiVargaChart
typealias AntardashaPeriodData = FfiAntardashaPeriod
typealias DashaPeriodData = FfiDashaPeriod
typealias VedicChartData = FfiVedicChart
typealias VargaDefinitionData = FfiVargaDefinition

val VEDIC_RASI_NAMES: List<String> by lazy { fortuneVedicRashiNames() }

val VARGA_DEFINITIONS: List<VargaDefinitionData> by lazy { fortuneVargaDefinitions() }

fun vedicSignFullLabel(index: Int): String {
    val idx = ((index % 12) + 12) % 12
    return "${VEDIC_RASI_NAMES[idx]} (${WESTERN_ZODIAC_SIGNS[idx]})"
}
