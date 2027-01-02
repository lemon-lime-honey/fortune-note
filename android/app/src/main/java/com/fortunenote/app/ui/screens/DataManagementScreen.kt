package com.fortunenote.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.BackupDocumentRef
import com.fortunenote.app.data.BackupPreview
import com.fortunenote.app.ui.DataManagementViewModel
import com.fortunenote.app.ui.components.AstroEditTopBar
import com.fortunenote.app.ui.theme.AstroTheme

private class BackupDocumentLaunchers(
    val launchExport: (String) -> Unit,
    val launchImport: () -> Unit
)

@Composable
private fun rememberBackupDocumentLaunchers(
    context: Context,
    viewModel: DataManagementViewModel
): BackupDocumentLaunchers {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.exportToDocument(
            destination = BackupDocumentRef(uri.toString()),
            onSaved = { Toast.makeText(context, context.getString(R.string.data_mgmt_saved_toast), Toast.LENGTH_SHORT).show() },
            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
        )
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.inspectImportDocument(
            source = BackupDocumentRef(uri.toString()),
            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
        )
    }
    return BackupDocumentLaunchers(
        launchExport = { fileName -> exportLauncher.launch(fileName) },
        launchImport = { importLauncher.launch(arrayOf("application/json", "*/*")) }
    )
}

@Composable
fun DataManagementScreen(
    profileCount: Int,
    horaryCount: Int,
    viewModel: DataManagementViewModel,
    onBack: () -> Unit,
    onDataRestored: () -> Unit
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    val state by viewModel.state.collectAsState()
    val launchers = rememberBackupDocumentLaunchers(context = context, viewModel = viewModel)

    Scaffold(
        topBar = { AstroEditTopBar(title = stringResource(R.string.data_mgmt_title), onBack = onBack) },
        containerColor = colors.background
    ) { padding ->
        DataManagementContent(
            modifier = Modifier.padding(padding),
            profileCount = profileCount,
            horaryCount = horaryCount,
            isProcessing = state.isProcessing,
            onShareBackup = {
                viewModel.shareBackup(
                    onReadyToShare = { doc -> launchBackupShareSheet(context, doc) },
                    onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                )
            },
            onSaveToFile = { launchers.launchExport(viewModel.defaultBackupFileName()) },
            onPickFile = launchers.launchImport
        )
    }

    val preview = state.previewData
    if (state.showPreviewDialog && preview != null) {
        RestorePreviewDialog(
            preview = preview,
            replaceExisting = state.replaceExisting,
            onReplaceModeChange = viewModel::setReplaceMode,
            onDismiss = viewModel::dismissPreview,
            onConfirm = {
                viewModel.confirmImport(
                    onRestored = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        onDataRestored()
                    },
                    onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                )
            }
        )
    }
}

@Composable
private fun DataManagementContent(
    modifier: Modifier,
    profileCount: Int,
    horaryCount: Int,
    isProcessing: Boolean,
    onShareBackup: () -> Unit,
    onSaveToFile: () -> Unit,
    onPickFile: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StoredDataSummaryCard(profileCount = profileCount, horaryCount = horaryCount)
        BackupExportCard(
            isProcessing = isProcessing,
            onShareBackup = onShareBackup,
            onSaveToFile = onSaveToFile
        )
        BackupImportCard(isProcessing = isProcessing, onPickFile = onPickFile)
        DataSafetyNoticeCard()
    }
}

@Composable
private fun StoredDataSummaryCard(profileCount: Int, horaryCount: Int) {
    val colors = AstroTheme.colors
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.data_mgmt_summary_title), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.data_mgmt_profiles_label), fontSize = 12.sp, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(R.string.data_mgmt_count_fmt, profileCount), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.accentPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.data_mgmt_horary_label), fontSize = 12.sp, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(R.string.data_mgmt_count_fmt, horaryCount), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.accentPrimary)
                }
            }
        }
    }
}

@Composable
private fun BackupExportCard(
    isProcessing: Boolean,
    onShareBackup: () -> Unit,
    onSaveToFile: () -> Unit
) {
    val colors = AstroTheme.colors
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.background),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.data_mgmt_export_title), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                stringResource(R.string.data_mgmt_export_desc),
                fontSize = 12.sp,
                color = colors.textSecondary,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onShareBackup,
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.data_mgmt_btn_share), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSaveToFile,
                enabled = !isProcessing,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                border = BorderStroke(1.dp, colors.textSecondary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.data_mgmt_btn_save_file), fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun BackupImportCard(isProcessing: Boolean, onPickFile: () -> Unit) {
    val colors = AstroTheme.colors
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.background),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.data_mgmt_import_title), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                stringResource(R.string.data_mgmt_import_desc),
                fontSize = 12.sp,
                color = colors.textSecondary,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onPickFile,
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = colors.sajuSlate),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.data_mgmt_btn_import), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DataSafetyNoticeCard() {
    val colors = AstroTheme.colors
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Info, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp).padding(top = 2.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(stringResource(R.string.data_mgmt_notice_title), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    stringResource(R.string.data_mgmt_notice_body),
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun RestorePreviewDialog(
    preview: BackupPreview,
    replaceExisting: Boolean,
    onReplaceModeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = AstroTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.data_mgmt_preview_title), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.data_mgmt_preview_subtitle), fontSize = 13.sp, color = colors.textPrimary)
                HorizontalDivider(color = colors.border)
                Text(stringResource(R.string.data_mgmt_preview_exported_fmt, preview.exportedAt.take(19).replace('T', ' ')), fontSize = 12.sp, color = colors.textSecondary)
                Text(stringResource(R.string.data_mgmt_preview_profiles_fmt, preview.profileCount), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text(stringResource(R.string.data_mgmt_preview_horary_fmt, preview.horaryCount), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                HorizontalDivider(color = colors.border)
                Text(stringResource(R.string.data_mgmt_preview_mode_title), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !replaceExisting, onClick = { onReplaceModeChange(false) })
                    Text(stringResource(R.string.data_mgmt_preview_mode_merge), fontSize = 12.sp, color = colors.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = replaceExisting, onClick = { onReplaceModeChange(true) })
                    Text(stringResource(R.string.data_mgmt_preview_mode_replace), fontSize = 12.sp, color = colors.crimsonAlert)
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary)) {
                Text(stringResource(R.string.data_mgmt_preview_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        },
        containerColor = colors.background
    )
}

private fun launchBackupShareSheet(context: Context, document: BackupDocumentRef) {
    val fileUri = Uri.parse(document.uriString)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, fileUri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.backup_share_subject))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.backup_share_chooser_title)))
}
