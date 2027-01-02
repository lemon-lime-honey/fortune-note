package com.fortunenote.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.fortunenote.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JvmInline
value class BackupDocumentRef(val uriString: String)

interface BackupFileGateway {
    fun generateBackupFileName(): String
    suspend fun createShareDocument(jsonContent: String): Result<BackupDocumentRef>
    suspend fun writeDocument(destination: BackupDocumentRef, jsonContent: String): Result<Unit>
    suspend fun readDocument(source: BackupDocumentRef): Result<String>
}

class AndroidBackupFileGateway(
    private val appContext: Context
) : BackupFileGateway {
    override fun generateBackupFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "fortune_note_backup_$timestamp.json"
    }

    override suspend fun createShareDocument(jsonContent: String): Result<BackupDocumentRef> =
        withContext(Dispatchers.IO) {
            runCatching {
                val backupDir = File(appContext.cacheDir, "backups")
                if (!backupDir.exists()) {
                    backupDir.mkdirs()
                }
                backupDir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
                    ?.forEach { it.delete() }
                val file = File(backupDir, generateBackupFileName())
                file.writeText(jsonContent, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
                BackupDocumentRef(uri.toString())
            }
        }

    override suspend fun writeDocument(
        destination: BackupDocumentRef,
        jsonContent: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(destination.uriString)
            appContext.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException(appContext.getString(R.string.err_backup_output_stream))
        }
    }

    override suspend fun readDocument(source: BackupDocumentRef): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(source.uriString)
                appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: throw IllegalStateException(appContext.getString(R.string.err_backup_input_stream))
            }
        }
}
