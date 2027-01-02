package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.BackupDataSource
import com.fortunenote.app.data.BackupDocumentRef
import com.fortunenote.app.data.BackupFileGateway
import com.fortunenote.app.data.BackupPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiMessages(
    val saveFailed: String,
    val exportFailed: String,
    val verifyFailed: String,
    val restoreFailed: String,
    val unknownTimestamp: String,
    val formatRestoreSuccess: (importedProfiles: Int, importedHorary: Int) -> String
)

data class DataManagementUiState(
    val isProcessing: Boolean = false,
    val previewData: BackupPreview? = null,
    val showPreviewDialog: Boolean = false,
    val replaceExisting: Boolean = false
)

class DataManagementViewModel(
    private val backupDataSource: BackupDataSource,
    private val fileGateway: BackupFileGateway,
    private val messages: BackupUiMessages
) : ViewModel() {
    private val _state = MutableStateFlow(DataManagementUiState())
    val state: StateFlow<DataManagementUiState> = _state.asStateFlow()

    fun defaultBackupFileName(): String = fileGateway.generateBackupFileName()

    fun setReplaceMode(replace: Boolean) {
        _state.update { it.copy(replaceExisting = replace) }
    }

    fun dismissPreview() {
        _state.update { it.copy(showPreviewDialog = false) }
    }

    fun exportToDocument(
        destination: BackupDocumentRef,
        onSaved: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    fileGateway.writeDocument(destination, jsonStr)
                        .onSuccess { onSaved() }
                        .onFailure { err -> onError(err.localizedMessage ?: messages.saveFailed) }
                }
                .onFailure { err -> onError(err.localizedMessage ?: messages.exportFailed) }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun shareBackup(
        onReadyToShare: (BackupDocumentRef) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    fileGateway.createShareDocument(jsonStr)
                        .onSuccess(onReadyToShare)
                        .onFailure { err -> onError(err.localizedMessage ?: messages.exportFailed) }
                }
                .onFailure { err -> onError(err.localizedMessage ?: messages.exportFailed) }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun inspectImportDocument(
        source: BackupDocumentRef,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            val previewResult = fileGateway.readDocument(source).fold(
                onSuccess = { rawJson -> backupDataSource.validateBackupPreview(rawJson) },
                onFailure = { err -> Result.failure(err) }
            )
            previewResult
                .onSuccess { preview ->
                    val normalizedPreview = if (preview.exportedAt.isBlank()) {
                        preview.copy(exportedAt = messages.unknownTimestamp)
                    } else {
                        preview
                    }
                    _state.update {
                        it.copy(isProcessing = false, previewData = normalizedPreview, showPreviewDialog = true)
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: messages.verifyFailed)
                }
        }
    }

    fun confirmImport(
        onRestored: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val current = _state.value
        val preview = current.previewData ?: return
        _state.update { it.copy(showPreviewDialog = false, isProcessing = true) }
        viewModelScope.launch {
            backupDataSource.importBackupJson(preview.rawJson, current.replaceExisting)
                .onSuccess { summary ->
                    _state.update { it.copy(isProcessing = false, previewData = null) }
                    onRestored(messages.formatRestoreSuccess(summary.importedProfiles, summary.importedHorary))
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: messages.restoreFailed)
                }
        }
    }

    companion object {
        fun factory(
            backupDataSource: BackupDataSource,
            fileGateway: BackupFileGateway,
            messages: BackupUiMessages
        ): ViewModelProvider.Factory =
            singleViewModelFactory { DataManagementViewModel(backupDataSource, fileGateway, messages) }
    }
}
