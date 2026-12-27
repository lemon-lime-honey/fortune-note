package com.fortunenote.app.data

import uniffi.fortune_backend.FfiAnnualProfection
import uniffi.fortune_backend.FfiAntisciaPoint
import uniffi.fortune_backend.FfiArabicPart
import uniffi.fortune_backend.FfiCalculationOptions
import uniffi.fortune_backend.FfiFixedStarConjunction
import uniffi.fortune_backend.FfiFixedStarInfo
import uniffi.fortune_backend.FfiHellenisticAnglePoints
import uniffi.fortune_backend.FfiHellenisticData
import uniffi.fortune_backend.FfiHellenisticPlanetCondition
import uniffi.fortune_backend.FfiHouseCuspDignity
import uniffi.fortune_backend.FfiMoonCondition
import uniffi.fortune_backend.FfiMutualReception
import uniffi.fortune_backend.FfiPerfectionReport
import uniffi.fortune_backend.FfiPlanetDignity
import uniffi.fortune_backend.FfiPlanetaryHours
import uniffi.fortune_backend.FfiPlanetaryReturn
import uniffi.fortune_backend.FfiPredictiveAspect
import uniffi.fortune_backend.FfiPredictiveSuite
import uniffi.fortune_backend.FfiPredictiveSuiteRequest
import uniffi.fortune_backend.FfiPrenatalSyzygy
import uniffi.fortune_backend.FfiPrimaryDirectionContact
import uniffi.fortune_backend.FfiProgressedBody
import uniffi.fortune_backend.FfiReturnAspectContact
import uniffi.fortune_backend.FfiSecondaryProgression
import uniffi.fortune_backend.FfiSolarArcBody
import uniffi.fortune_backend.FfiSolarArcResult
import uniffi.fortune_backend.FfiSolarReturn
import uniffi.fortune_backend.FfiTraditionalAspect
import uniffi.fortune_backend.FfiTransitContact
import uniffi.fortune_backend.FfiWesternAspect
import uniffi.fortune_backend.FfiWesternChart
import uniffi.fortune_backend.FfiWesternHouseSystem
import uniffi.fortune_backend.FfiWesternNode
import uniffi.fortune_backend.FfiWesternPlanet
import uniffi.fortune_backend.FfiWesternTradition
import uniffi.fortune_backend.FfiWesternTraditionalData

typealias WesternHouseSystemDto = FfiWesternHouseSystem
typealias WesternTraditionDto = FfiWesternTradition
typealias CalculationOptionsDto = FfiCalculationOptions
typealias WesternPlanetData = FfiWesternPlanet
typealias WesternNodeData = FfiWesternNode
typealias WesternAspectData = FfiWesternAspect
typealias PlanetDignityData = FfiPlanetDignity
typealias MoonConditionData = FfiMoonCondition
typealias PlanetaryHoursData = FfiPlanetaryHours
typealias TraditionalAspectData = FfiTraditionalAspect
typealias MutualReceptionData = FfiMutualReception
typealias PerfectionReportData = FfiPerfectionReport
typealias AntisciaPointData = FfiAntisciaPoint
typealias HouseCuspDignityData = FfiHouseCuspDignity
typealias ArabicPartData = FfiArabicPart
typealias FixedStarConjunctionData = FfiFixedStarConjunction
typealias FixedStarInfoData = FfiFixedStarInfo
typealias PrenatalSyzygyData = FfiPrenatalSyzygy
typealias WesternTraditionalData = FfiWesternTraditionalData
typealias HellenisticPlanetConditionData = FfiHellenisticPlanetCondition
typealias HellenisticAnglePointsData = FfiHellenisticAnglePoints
typealias HellenisticData = FfiHellenisticData
typealias WesternChartData = FfiWesternChart
typealias PredictiveSuiteRequestDto = FfiPredictiveSuiteRequest
typealias AnnualProfectionData = FfiAnnualProfection
typealias SolarArcBodyData = FfiSolarArcBody
typealias PredictiveAspectData = FfiPredictiveAspect
typealias SolarArcResultData = FfiSolarArcResult
typealias ProgressedBodyData = FfiProgressedBody
typealias SecondaryProgressionData = FfiSecondaryProgression
typealias ReturnAspectContactData = FfiReturnAspectContact
typealias SolarReturnData = FfiSolarReturn
typealias PlanetaryReturnData = FfiPlanetaryReturn
typealias TransitContactData = FfiTransitContact
typealias PrimaryDirectionContactData = FfiPrimaryDirectionContact
typealias PredictiveSuiteData = FfiPredictiveSuite

fun isWholeSignHouseSystem(
    western: WesternChartData?,
    selectedHouse: WesternHouseSystemDto? = null
): Boolean = (selectedHouse ?: western?.houseSystem) == WesternHouseSystemDto.WHOLE_SIGN

fun mergeSolarAndPlanetaryReturns(data: PredictiveSuiteData): List<PlanetaryReturnData> = buildList {
    val sr = data.solarReturn
    val hasSun = data.planetaryReturns.any { it.returnBody.equals("Sun", ignoreCase = true) }
    if (sr != null && !hasSun) {
        add(
            PlanetaryReturnData(
                targetYear = sr.returnYear,
                returnBody = "Sun",
                returnDateUtc = sr.returnDateUtc,
                exactJdUt1 = sr.exactJdUt1,
                bodyLongitude = sr.sunLongitude,
                isRetrograde = false,
                speed = 1.0,
                ascendant = sr.ascendant,
                midheaven = sr.midheaven,
                houseCusps = sr.houseCusps,
                returnPlanets = sr.planets,
                natalAspects = sr.natalAspects,
                returnInternalAspects = emptyList()
            )
        )
    }
    addAll(data.planetaryReturns)
}
