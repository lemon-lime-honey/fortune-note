package com.fortunenote.app.ui

import android.content.Context
import com.fortunenote.app.R

fun createBackupUiMessages(context: Context): BackupUiMessages = BackupUiMessages(
    saveFailed = context.getString(R.string.err_backup_save_failed),
    exportFailed = context.getString(R.string.err_backup_export_failed),
    verifyFailed = context.getString(R.string.err_backup_verify_failed),
    restoreFailed = context.getString(R.string.err_backup_restore_failed),
    unknownTimestamp = context.getString(R.string.backup_unknown_timestamp),
    formatRestoreSuccess = { profilesCount, horaryCount ->
        context.getString(R.string.data_mgmt_restore_success_fmt, profilesCount, horaryCount)
    }
)

fun createChartErrorMessages(context: Context): ChartErrorMessages = ChartErrorMessages(
    sajuFailed = context.getString(R.string.err_saju_calc_failed),
    westernFailed = context.getString(R.string.err_western_calc_failed),
    vedicFailed = context.getString(R.string.err_vedic_calc_failed),
    predictiveFailed = context.getString(R.string.err_predictive_calc_failed)
)
