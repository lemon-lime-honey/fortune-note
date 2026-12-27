package com.fortunenote.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.fortunenote.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val EXPECTED_BACKUP_APP_ID = "fortune-note"
private const val CURRENT_BACKUP_VERSION = 1

enum class BackupErrorKind {
    SAVE,
    EXPORT,
    VERIFY,
    RESTORE
}

interface BackupFileGateway {
    fun generateBackupFileName(): String
    suspend fun createShareUri(jsonContent: String): Result<Uri>
    suspend fun saveToUri(destinationUri: Uri, jsonContent: String): Result<Unit>
    suspend fun readAndValidatePreview(sourceUri: Uri): Result<BackupPreview>
    fun formatRestoreSuccess(importedProfiles: Int, importedHorary: Int): String
    fun fallbackError(kind: BackupErrorKind): String
}

class AndroidBackupFileGateway(
    private val appContext: Context
) : BackupFileGateway {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override fun generateBackupFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "fortune_note_backup_$timestamp.json"
    }

    override suspend fun createShareUri(jsonContent: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val backupDir = File(appContext.cacheDir, "backups")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }
            backupDir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
                ?.forEach { it.delete() }
            val file = File(backupDir, generateBackupFileName())
            file.writeText(jsonContent, Charsets.UTF_8)
            FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        }
    }

    override suspend fun saveToUri(destinationUri: Uri, jsonContent: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                appContext.contentResolver.openOutputStream(destinationUri, "wt")?.use { out ->
                    out.write(jsonContent.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: throw IllegalStateException(appContext.getString(R.string.err_backup_output_stream))
            }
        }

    override suspend fun readAndValidatePreview(sourceUri: Uri): Result<BackupPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = appContext.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use {
                    it.readText()
                } ?: throw IllegalStateException(appContext.getString(R.string.err_backup_input_stream))

                val jsonObj = json.parseToJsonElement(content).jsonObject
                val app = jsonObj["app"]?.jsonPrimitive?.content
                    ?: throw IllegalArgumentException(appContext.getString(R.string.err_backup_missing_app))
                if (app != EXPECTED_BACKUP_APP_ID) {
                    throw IllegalArgumentException(appContext.getString(R.string.err_backup_wrong_app_fmt, app))
                }

                val version = jsonObj["version"]?.jsonPrimitive?.intOrNull ?: CURRENT_BACKUP_VERSION
                if (version != CURRENT_BACKUP_VERSION) {
                    throw IllegalArgumentException(
                        appContext.getString(R.string.err_backup_unsupported_version_fmt, version)
                    )
                }

                val exportedAt = jsonObj["exported_at"]?.jsonPrimitive?.content
                    ?: appContext.getString(R.string.backup_unknown_timestamp)
                val profileCount = jsonObj["profiles"]?.jsonArray?.size ?: 0
                val horaryCount = jsonObj["horary_questions"]?.jsonArray?.size ?: 0

                BackupPreview(
                    app = app,
                    version = version,
                    exportedAt = exportedAt,
                    profileCount = profileCount,
                    horaryCount = horaryCount,
                    rawJson = content
                )
            }
        }

    override fun formatRestoreSuccess(importedProfiles: Int, importedHorary: Int): String =
        appContext.getString(R.string.data_mgmt_restore_success_fmt, importedProfiles, importedHorary)

    override fun fallbackError(kind: BackupErrorKind): String = appContext.getString(
        when (kind) {
            BackupErrorKind.SAVE -> R.string.err_backup_save_failed
            BackupErrorKind.EXPORT -> R.string.err_backup_export_failed
            BackupErrorKind.VERIFY -> R.string.err_backup_verify_failed
            BackupErrorKind.RESTORE -> R.string.err_backup_restore_failed
        }
    )
}

fun launchBackupShareSheet(context: Context, fileUri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, fileUri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.backup_share_subject))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.backup_share_chooser_title)))
}
