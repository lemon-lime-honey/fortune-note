package com.fortunenote.app.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.CreateHoraryRequest
import com.fortunenote.app.data.DEFAULT_HORARY_CATEGORY
import com.fortunenote.app.data.DateTimeFormFields
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.LocationSearcher
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.buildValidatedFormRequest
import com.fortunenote.app.ui.components.AstroEditTopBar
import com.fortunenote.app.ui.components.AstroOutlinedTextField
import com.fortunenote.app.ui.components.AstroPrimarySaveButton
import com.fortunenote.app.ui.components.DateInputRow
import com.fortunenote.app.ui.components.LocationPicker
import com.fortunenote.app.ui.components.TimeInputRow
import com.fortunenote.app.ui.components.rememberGpsLocationRequester
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar
import java.util.Locale

private data class HoraryFormDraft(
    val title: String,
    val category: String,
    val questionText: String,
    val querentProfileId: String?,
    val resultNotes: String,
    val fields: DateTimeFormFields,
    val latitude: Double?,
    val longitude: Double?,
    val isCoordinateInputValid: Boolean
)

private fun buildHoraryRequest(context: Context, draft: HoraryFormDraft): Result<CreateHoraryRequest> =
    buildValidatedFormRequest(
        context = context,
        rawPrimaryText = draft.title,
        requiredErrorResId = R.string.err_title_required,
        isCoordinateInputValid = draft.isCoordinateInputValid,
        fields = draft.fields,
        latitude = draft.latitude,
        longitude = draft.longitude
    ) { trimmedTitle, dt ->
        CreateHoraryRequest(
            title = trimmedTitle,
            category = draft.category.trim(),
            questionText = draft.questionText.trim(),
            queryYear = dt.year,
            queryMonth = dt.month,
            queryDay = dt.day,
            queryHour = dt.hour,
            queryMinute = dt.minute,
            querySecond = dt.second,
            latitude = dt.latitude,
            longitude = dt.longitude,
            timezoneId = null,
            querentProfileId = draft.querentProfileId,
            resultNotes = draft.resultNotes.trim()
        )
    }

@Composable
fun HoraryEditScreen(
    initialHorary: HoraryDto? = null,
    profiles: List<ProfileDto> = emptyList(),
    locationSearcher: LocationSearcher,
    onBack: () -> Unit,
    onSave: (CreateHoraryRequest) -> Unit
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    val isEditMode = initialHorary != null

    var title by remember(initialHorary) { mutableStateOf(initialHorary?.title ?: "") }
    var category by remember(initialHorary) { mutableStateOf(initialHorary?.category ?: DEFAULT_HORARY_CATEGORY) }
    var questionText by remember(initialHorary) { mutableStateOf(initialHorary?.questionText ?: "") }
    var querentProfileId by remember(initialHorary) { mutableStateOf(initialHorary?.querentProfileId) }
    var resultNotes by remember(initialHorary) { mutableStateOf(initialHorary?.resultNotes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val initCal = remember(initialHorary) { Calendar.getInstance() }
    var yearStr by remember(initialHorary) { mutableStateOf(initialHorary?.queryYear?.toString() ?: initCal.get(Calendar.YEAR).toString()) }
    var monthStr by remember(initialHorary) { mutableStateOf(initialHorary?.queryMonth?.toString() ?: (initCal.get(Calendar.MONTH) + 1).toString()) }
    var dayStr by remember(initialHorary) { mutableStateOf(initialHorary?.queryDay?.toString() ?: initCal.get(Calendar.DAY_OF_MONTH).toString()) }
    var hourStr by remember(initialHorary) { mutableStateOf(initialHorary?.queryHour?.toString() ?: initCal.get(Calendar.HOUR_OF_DAY).toString()) }
    var minuteStr by remember(initialHorary) { mutableStateOf(initialHorary?.queryMinute?.toString() ?: initCal.get(Calendar.MINUTE).toString()) }
    var secondStr by remember(initialHorary) { mutableStateOf(initialHorary?.querySecond?.toInt()?.toString() ?: initCal.get(Calendar.SECOND).toString()) }
    var latitude by remember(initialHorary) { mutableStateOf(initialHorary?.latitude) }
    var longitude by remember(initialHorary) { mutableStateOf(initialHorary?.longitude) }
    var isCoordinateInputValid by remember { mutableStateOf(true) }

    val gps = rememberGpsLocationRequester(
        onSuccess = { lat, lon -> latitude = lat; longitude = lon },
        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
        onPermissionDenied = {
            Toast.makeText(context, context.getString(R.string.location_gps_permission_denied), Toast.LENGTH_SHORT).show()
        }
    )
    val barTitle = stringResource(if (isEditMode) R.string.horary_title_edit else R.string.horary_title_add)

    Scaffold(
        topBar = { AstroEditTopBar(title = barTitle, onBack = onBack) },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HoraryCaptureNowButton {
                val now = Calendar.getInstance()
                yearStr = now.get(Calendar.YEAR).toString()
                monthStr = (now.get(Calendar.MONTH) + 1).toString()
                dayStr = now.get(Calendar.DAY_OF_MONTH).toString()
                hourStr = now.get(Calendar.HOUR_OF_DAY).toString()
                minuteStr = now.get(Calendar.MINUTE).toString()
                secondStr = now.get(Calendar.SECOND).toString()
                gps.requestLocation()
                Toast.makeText(context, context.getString(R.string.horary_captured_toast), Toast.LENGTH_SHORT).show()
            }
            HoraryMetaFieldsSection(
                title = title,
                category = category,
                questionText = questionText,
                resultNotes = resultNotes,
                profiles = profiles,
                querentProfileId = querentProfileId,
                onTitleChange = { title = it },
                onCategoryChange = { category = it },
                onQuestionChange = { questionText = it },
                onNotesChange = { resultNotes = it },
                onSelectProfile = { querentProfileId = it }
            )
            Text(stringResource(R.string.horary_label_datetime), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            DateInputRow(yearStr, monthStr, dayStr, { yearStr = it }, { monthStr = it }, { dayStr = it }, spacing = 6.dp)
            TimeInputRow(hourStr, minuteStr, secondStr, { hourStr = it }, { minuteStr = it }, { secondStr = it }, spacing = 6.dp)
            LocationPicker(
                latitude = latitude,
                longitude = longitude,
                locationSearcher = locationSearcher,
                onLocationChanged = { lat, lon -> latitude = lat; longitude = lon },
                gpsRequester = gps,
                onValidationChanged = { isCoordinateInputValid = it }
            )
            validationError?.let { err ->
                Text(err, color = colors.crimsonAlert, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            AstroPrimarySaveButton(isEditMode = isEditMode) {
                val draft = HoraryFormDraft(
                    title = title,
                    category = category,
                    questionText = questionText,
                    querentProfileId = querentProfileId,
                    resultNotes = resultNotes,
                    fields = DateTimeFormFields(yearStr, monthStr, dayStr, hourStr, minuteStr, secondStr, allowBlankSecond = false),
                    latitude = latitude,
                    longitude = longitude,
                    isCoordinateInputValid = isCoordinateInputValid
                )
                buildHoraryRequest(context, draft)
                    .onSuccess { validationError = null; onSave(it) }
                    .onFailure { validationError = it.message }
            }
        }
    }
}

@Composable
private fun HoraryMetaFieldsSection(
    title: String,
    category: String,
    questionText: String,
    resultNotes: String,
    profiles: List<ProfileDto>,
    querentProfileId: String?,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onQuestionChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSelectProfile: (String?) -> Unit
) {
    AstroOutlinedTextField(stringResource(R.string.horary_label_title), title, onTitleChange, singleLine = true)
    AstroOutlinedTextField(stringResource(R.string.horary_label_category), category, onCategoryChange, singleLine = true)
    QuerentProfileDropdown(profiles = profiles, selectedProfileId = querentProfileId, onSelectProfile = onSelectProfile)
    AstroOutlinedTextField(stringResource(R.string.horary_label_question), questionText, onQuestionChange, minLines = 3)
    AstroOutlinedTextField(stringResource(R.string.horary_label_notes), resultNotes, onNotesChange, minLines = 2)
}

@Composable
private fun HoraryCaptureNowButton(onClick: () -> Unit) {
    val colors = AstroTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(Icons.Default.FlashOn, contentDescription = null, tint = colors.celestialBlue)
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.horary_capture_now), color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuerentProfileDropdown(
    profiles: List<ProfileDto>,
    selectedProfileId: String?,
    onSelectProfile: (String?) -> Unit
) {
    val colors = AstroTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val noneLabel = stringResource(R.string.horary_querent_none)
    val selectedName = profiles.find { it.id == selectedProfileId }?.name ?: noneLabel

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.horary_label_querent), color = colors.textSecondary) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accentPrimary, unfocusedBorderColor = colors.border)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(noneLabel) },
                onClick = { onSelectProfile(null); expanded = false }
            )
            profiles.forEach { prof ->
                val dateLabel = String.format(Locale.US, "%04d-%02d-%02d", prof.birthYear, prof.birthMonth, prof.birthDay)
                DropdownMenuItem(
                    text = { Text("${prof.name} ($dateLabel)") },
                    onClick = { onSelectProfile(prof.id); expanded = false }
                )
            }
        }
    }
}
