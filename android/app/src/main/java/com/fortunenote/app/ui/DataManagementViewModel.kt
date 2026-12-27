package com.fortunenote.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fortunenote.app.data.BackupDataSource
import com.fortunenote.app.data.BackupManager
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
    private val backupDataSource: BackupDataSource
) : ViewModel() {
    private val _state = MutableStateFlow(DataManagementUiState())
    val state: StateFlow<DataManagementUiState> = _state.asStateFlow()

    fun setReplaceMode(replace: Boolean) {
        _state.update { it.copy(replaceExisting = replace) }
    }

    fun dismissPreview() {
        _state.update { it.copy(showPreviewDialog = false) }
    }

    fun exportToUri(
        context: Context,
        destinationUri: Uri,
        onSaved: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    BackupManager.saveBackupToUri(context, destinationUri, jsonStr)
                        .onSuccess { onSaved() }
                        .onFailure { onError(it.localizedMessage ?: "Failed to save backup file.") }
                }
                .onFailure { onError(it.localizedMessage ?: "Failed to serialize backup JSON.") }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun shareBackup(
        context: Context,
        onReadyToShare: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            backupDataSource.exportBackupJson()
                .onSuccess { jsonStr ->
                    val uri = BackupManager.createBackupFileForShare(context, jsonStr)
                    onReadyToShare(uri)
                }
                .onFailure { onError(it.localizedMessage ?: "Failed to create backup file.") }
            _state.update { it.copy(isProcessing = false) }
        }
    }

    fun inspectImportUri(
        context: Context,
        sourceUri: Uri,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            BackupManager.readAndParseBackup(context, sourceUri)
                .onSuccess { preview ->
                    _state.update {
                        it.copy(isProcessing = false, previewData = preview, showPreviewDialog = true)
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: "Backup verification failed.")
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
                    onRestored(summary.message)
                }
                .onFailure { err ->
                    _state.update { it.copy(isProcessing = false) }
                    onError(err.localizedMessage ?: "Backup restore failed.")
                }
        }
    }

    companion object {
        fun factory(backupDataSource: BackupDataSource): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DataManagementViewModel(backupDataSource) as T
                }
            }
    }
}
