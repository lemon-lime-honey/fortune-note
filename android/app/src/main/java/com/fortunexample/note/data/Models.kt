package com.fortunexample.note.data

import uniffi.fortune_backend.FfiCalendarDate
import uniffi.fortune_backend.FfiCreateHoraryParams
import uniffi.fortune_backend.FfiCreateProfileParams
import uniffi.fortune_backend.FfiDaeUnPeriod
import uniffi.fortune_backend.FfiFortuneCalculationOutput
import uniffi.fortune_backend.FfiHoraryDetailBundle
import uniffi.fortune_backend.FfiHoraryQuestion
import uniffi.fortune_backend.FfiImportSummary
import uniffi.fortune_backend.FfiPillar
import uniffi.fortune_backend.FfiProfile
import uniffi.fortune_backend.FfiSajuCalculationOutput
import uniffi.fortune_backend.FfiSajuChart
import uniffi.fortune_backend.FfiSajuMarkdownOptions
import uniffi.fortune_backend.FfiVedicCalculationOutput
import uniffi.fortune_backend.FfiVedicMarkdownOptions
import uniffi.fortune_backend.FfiWesternCalculationOutput
import uniffi.fortune_backend.FfiWesternMarkdownOptions
import uniffi.fortune_backend.fortuneZodiacSignNames

typealias ProfileDto = FfiProfile
typealias CreateProfileRequest = FfiCreateProfileParams
typealias UpdateProfileRequest = FfiCreateProfileParams
typealias HoraryDto = FfiHoraryQuestion
typealias CreateHoraryRequest = FfiCreateHoraryParams
typealias UpdateHoraryRequest = FfiCreateHoraryParams
typealias PillarData = FfiPillar
typealias DaeUnPeriodData = FfiDaeUnPeriod
typealias SajuChartData = FfiSajuChart
typealias FortuneChartOutput = FfiFortuneCalculationOutput
typealias HoraryDetailBundleDto = FfiHoraryDetailBundle
typealias SajuCalculationOutputDto = FfiSajuCalculationOutput
typealias WesternCalculationOutputDto = FfiWesternCalculationOutput
typealias VedicCalculationOutputDto = FfiVedicCalculationOutput
typealias ImportSummaryDto = FfiImportSummary
typealias CalendarDateDto = FfiCalendarDate
typealias SajuMarkdownOptionsDto = FfiSajuMarkdownOptions
typealias WesternMarkdownOptionsDto = FfiWesternMarkdownOptions
typealias VedicMarkdownOptionsDto = FfiVedicMarkdownOptions

data class BackupPreview(
    val app: String,
    val version: Int,
    val exportedAt: String,
    val profileCount: Int,
    val horaryCount: Int,
    val rawJson: String
)

val WESTERN_ZODIAC_SIGNS: List<String> by lazy { fortuneZodiacSignNames() }

fun getZodiacSignName(index: Int): String =
    WESTERN_ZODIAC_SIGNS.getOrElse(((index % 12) + 12) % 12) { "" }
