package com.fortunenote.app.ui

import android.content.Context
import com.fortunenote.app.R
import uniffi.fortune_backend.FortuneBackendFfiException

private const val MISSING_APP_DETAIL = "Missing backup app identifier"
private val WRONG_APP_REGEX = Regex("""^Not a fortune-note backup payload \(app: (.+)\)$""")
private val UNSUPPORTED_VERSION_REGEX =
    Regex("""^Unsupported backup schema version: v(-?\d+)\b""")

private fun formatBackupValidationDetail(
    context: Context,
    detail: String,
    fallback: String
): String {
    if (detail == MISSING_APP_DETAIL) {
        return context.getString(R.string.err_backup_missing_app)
    }
    WRONG_APP_REGEX.find(detail)?.groupValues?.getOrNull(1)?.let { actualApp ->
        return context.getString(R.string.err_backup_wrong_app_fmt, actualApp)
    }
    UNSUPPORTED_VERSION_REGEX.find(detail)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { version ->
        return context.getString(R.string.err_backup_unsupported_version_fmt, version)
    }
    return fallback
}

fun resolveBackupThrowableMessage(context: Context, err: Throwable, fallback: String): String =
    when (err) {
        is FortuneBackendFfiException.ValidationException ->
            formatBackupValidationDetail(context, err.detail, fallback)
        is FortuneBackendFfiException -> fallback
        else -> err.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
    }

fun createBackupUiMessages(context: Context): BackupUiMessages {
    val appContext = context.applicationContext ?: context
    return BackupUiMessages(
        saveFailed = appContext.getString(R.string.err_backup_save_failed),
        exportFailed = appContext.getString(R.string.err_backup_export_failed),
        verifyFailed = appContext.getString(R.string.err_backup_verify_failed),
        restoreFailed = appContext.getString(R.string.err_backup_restore_failed),
        unknownTimestamp = appContext.getString(R.string.backup_unknown_timestamp),
        formatRestoreSuccess = { profilesCount, horaryCount ->
            appContext.getString(R.string.data_mgmt_restore_success_fmt, profilesCount, horaryCount)
        },
        resolveError = { err, fallback -> resolveBackupThrowableMessage(appContext, err, fallback) }
    )
}

fun createChartErrorMessages(context: Context): ChartErrorMessages = ChartErrorMessages(
    sajuFailed = context.getString(R.string.err_saju_calc_failed),
    westernFailed = context.getString(R.string.err_western_calc_failed),
    vedicFailed = context.getString(R.string.err_vedic_calc_failed),
    predictiveFailed = context.getString(R.string.err_predictive_calc_failed)
)
