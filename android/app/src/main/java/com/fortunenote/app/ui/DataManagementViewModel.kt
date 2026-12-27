package com.fortunenote.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.BackupDataSource
import com.fortunenote.app.data.BackupErrorKind
import com.fortunenote.app.data.BackupFileGateway
import com.fortunenote.app.data.BackupPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DataManagementUiState(
    val isProcessing: Boolean = false,
    val previewData: BackupPreview? = null,
    val showPreviewDialog: Boolean = false,
    val replaceExisting: Boolean = false
)

class DataManagementViewModel(
    private val backupDataSource: BackupDataSource,
    private val fileGateway: BackupFileGateway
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

    fun exportToUri(
        destinationUri: Uri,
        onSaved: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    fileGateway.saveToUri(destinationUri, jsonStr)
                        .onSuccess { onSaved() }
                        .onFailure { err ->
                            onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.SAVE))
                        }
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.EXPORT))
                }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun shareBackup(
        onReadyToShare: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    fileGateway.createShareUri(jsonStr)
                        .onSuccess(onReadyToShare)
                        .onFailure { err ->
                            onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.EXPORT))
                        }
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.EXPORT))
                }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun inspectImportUri(
        sourceUri: Uri,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            fileGateway.readAndValidatePreview(sourceUri)
                .onSuccess { preview ->
                    _state.update {
                        it.copy(isProcessing = false, previewData = preview, showPreviewDialog = true)
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.VERIFY))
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
                    onRestored(
                        fileGateway.formatRestoreSuccess(summary.importedProfiles, summary.importedHorary)
                    )
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: fileGateway.fallbackError(BackupErrorKind.RESTORE))
                }
        }
    }

    companion object {
        fun factory(
            backupDataSource: BackupDataSource,
            fileGateway: BackupFileGateway
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DataManagementViewModel(backupDataSource, fileGateway) as T
                }
            }
    }
}
