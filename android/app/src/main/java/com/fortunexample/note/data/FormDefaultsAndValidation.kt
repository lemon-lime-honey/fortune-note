package com.fortunexample.note.data

import uniffi.fortune_backend.FfiCalendarDate
import uniffi.fortune_backend.FfiDateTimeCoordsInput
import uniffi.fortune_backend.FortuneBackendFfiException
import uniffi.fortune_backend.fortuneCompletedAge
import uniffi.fortune_backend.fortuneValidateDatetimeAndCoords

const val DEFAULT_LATITUDE = 37.5665
const val DEFAULT_LONGITUDE = 126.9780
const val DEFAULT_BIRTH_YEAR = "2000"
const val DEFAULT_BIRTH_MONTH = "1"
const val DEFAULT_BIRTH_DAY = "1"
const val DEFAULT_BIRTH_HOUR = "12"
const val DEFAULT_BIRTH_MINUTE = "0"
const val DEFAULT_BIRTH_SECOND = "0"
const val DEFAULT_HORARY_CATEGORY = "Career"
const val DEFAULT_HOUSE_SYSTEM = "Regiomontanus"

data class DateTimeFormFields(
    val yearStr: String,
    val monthStr: String,
    val dayStr: String,
    val hourStr: String,
    val minuteStr: String,
    val secondStr: String,
    val allowBlankSecond: Boolean = false
)

data class ValidatedDateTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val second: Double
)

sealed interface FormValidationResult {
    data class Valid(val value: ValidatedDateTime) : FormValidationResult
    data class Invalid(val message: String) : FormValidationResult
}

fun validateDateTimeAndCoordinates(
    fields: DateTimeFormFields,
    latitude: Double,
    longitude: Double
): FormValidationResult {
    val y = fields.yearStr.toIntOrNull()
        ?: return FormValidationResult.Invalid("올바른 연도를 입력해 주세요 (-4000~3000).")
    val m = fields.monthStr.toIntOrNull()
        ?: return FormValidationResult.Invalid("올바른 월을 입력해 주세요 (1~12).")
    val d = fields.dayStr.toIntOrNull()
        ?: return FormValidationResult.Invalid("올바른 일을 입력해 주세요 (1~31).")
    val h = fields.hourStr.toIntOrNull()
        ?: return FormValidationResult.Invalid("올바른 시를 입력해 주세요 (0~23).")
    val min = fields.minuteStr.toIntOrNull()
        ?: return FormValidationResult.Invalid("올바른 분을 입력해 주세요 (0~59).")
    val sec = if (fields.allowBlankSecond && fields.secondStr.isBlank()) {
        0.0
    } else {
        fields.secondStr.toDoubleOrNull()
    } ?: return FormValidationResult.Invalid("올바른 초를 입력해 주세요 (0~59.99).")

    return try {
        fortuneValidateDatetimeAndCoords(
            FfiDateTimeCoordsInput(
                year = y,
                month = m,
                day = d,
                hour = h,
                minute = min,
                second = sec,
                latitude = latitude,
                longitude = longitude
            )
        )
        FormValidationResult.Valid(ValidatedDateTime(y, m, d, h, min, sec))
    } catch (e: FortuneBackendFfiException) {
        FormValidationResult.Invalid(e.message ?: "입력한 일시 또는 좌표가 유효하지 않습니다.")
    }
}

fun computeCompletedAge(
    birthYear: Int,
    birthMonth: Int,
    birthDay: Int,
    targetYear: Int,
    targetMonth: Int,
    targetDay: Int
): Int = fortuneCompletedAge(
    FfiCalendarDate(year = birthYear, month = birthMonth, day = birthDay),
    FfiCalendarDate(year = targetYear, month = targetMonth, day = targetDay)
)
