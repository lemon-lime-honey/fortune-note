package com.fortunenote.app.data

import android.content.Context
import com.fortunenote.app.R
import uniffi.fortune_backend.FfiCalendarDate
import uniffi.fortune_backend.FfiDateTimeCoordsInput
import uniffi.fortune_backend.FortuneBackendFfiException
import uniffi.fortune_backend.fortuneCompletedAge
import uniffi.fortune_backend.fortuneValidateDatetimeAndCoords

const val DEFAULT_BIRTH_YEAR = "2000"
const val DEFAULT_BIRTH_MONTH = "1"
const val DEFAULT_BIRTH_DAY = "1"
const val DEFAULT_BIRTH_HOUR = "12"
const val DEFAULT_BIRTH_MINUTE = "0"
const val DEFAULT_BIRTH_SECOND = "0"
const val DEFAULT_HORARY_CATEGORY = "Career"
val DEFAULT_HOUSE_SYSTEM: WesternHouseSystemDto = WesternHouseSystemDto.REGIOMONTANUS

data class DateTimeFormFields(
    val yearStr: String,
    val monthStr: String,
    val dayStr: String,
    val hourStr: String,
    val minuteStr: String,
    val secondStr: String,
    val allowBlankSecond: Boolean = false
)

data class DateTimeCoordsDraft(
    val fields: DateTimeFormFields,
    val latitude: Double?,
    val longitude: Double?,
    val isCoordinateInputValid: Boolean
)

data class ValidatedDateTimeAndCoords(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val second: Double,
    val latitude: Double,
    val longitude: Double
)

sealed interface FormValidationResult {
    data class Valid(val value: ValidatedDateTimeAndCoords) : FormValidationResult
    data class Invalid(val message: String) : FormValidationResult
}

fun validateDateTimeAndCoordinates(
    context: Context,
    fields: DateTimeFormFields,
    latitude: Double?,
    longitude: Double?
): FormValidationResult {
    if (latitude == null || longitude == null) {
        return FormValidationResult.Invalid(context.getString(R.string.err_location_required))
    }
    val y = fields.yearStr.toIntOrNull()
        ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_year))
    val m = fields.monthStr.toIntOrNull()
        ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_month))
    val d = fields.dayStr.toIntOrNull()
        ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_day))
    val h = fields.hourStr.toIntOrNull()
        ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_hour))
    val min = fields.minuteStr.toIntOrNull()
        ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_minute))
    val sec = if (fields.allowBlankSecond && fields.secondStr.isBlank()) {
        0.0
    } else {
        fields.secondStr.toDoubleOrNull()
    } ?: return FormValidationResult.Invalid(context.getString(R.string.err_invalid_second))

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
        FormValidationResult.Valid(ValidatedDateTimeAndCoords(y, m, d, h, min, sec, latitude, longitude))
    } catch (e: FortuneBackendFfiException) {
        FormValidationResult.Invalid(e.message ?: context.getString(R.string.err_invalid_datetime_or_coords))
    }
}

fun <T> buildValidatedFormRequest(
    context: Context,
    rawPrimaryText: String,
    requiredErrorResId: Int,
    geoDraft: DateTimeCoordsDraft,
    mapper: (String, ValidatedDateTimeAndCoords) -> T
): Result<T> {
    val trimmed = rawPrimaryText.trim()
    if (trimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException(context.getString(requiredErrorResId)))
    }
    if (!geoDraft.isCoordinateInputValid) {
        return Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_coords)))
    }
    val validated = validateDateTimeAndCoordinates(
        context = context,
        fields = geoDraft.fields,
        latitude = geoDraft.latitude,
        longitude = geoDraft.longitude
    )
    return when (validated) {
        is FormValidationResult.Invalid -> Result.failure(IllegalArgumentException(validated.message))
        is FormValidationResult.Valid -> Result.success(mapper(trimmed, validated.value))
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
