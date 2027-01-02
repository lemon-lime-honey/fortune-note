package com.fortunenote.app.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.fortunenote.app.data.FormValidationResult
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.LocationSearcher
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.validateDateTimeAndCoordinates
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

private fun buildHoraryRequest(context: Context, draft: HoraryFormDraft): Result<CreateHoraryRequest> {
    val trimmedTitle = draft.title.trim()
    if (trimmedTitle.isEmpty()) {
        return Result.failure(IllegalArgumentException(context.getString(R.string.err_title_required)))
    }
    if (!draft.isCoordinateInputValid) {
        return Result.failure(IllegalArgumentException(context.getString(R.string.err_invalid_coords)))
    }
    return when (val result = validateDateTimeAndCoordinates(context, draft.fields, draft.latitude, draft.longitude)) {
        is FormValidationResult.Invalid -> Result.failure(IllegalArgumentException(result.message))
        is FormValidationResult.Valid -> {
            val dt = result.value
            Result.success(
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
            )
        }
    }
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
        onSuccess = { lat, lon ->
            latitude = lat
            longitude = lon
        },
        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
        onPermissionDenied = {
            Toast.makeText(context, context.getString(R.string.location_gps_permission_denied), Toast.LENGTH_SHORT).show()
        }
    )

    Scaffold(
        topBar = { HoraryEditTopBar(isEditMode = isEditMode, onBack = onBack) },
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

            HoraryTextField(stringResource(R.string.horary_label_title), title, { title = it }, singleLine = true)
            HoraryTextField(stringResource(R.string.horary_label_category), category, { category = it }, singleLine = true)
            QuerentProfileDropdown(profiles = profiles, selectedProfileId = querentProfileId, onSelectProfile = { querentProfileId = it })
            HoraryTextField(stringResource(R.string.horary_label_question), questionText, { questionText = it }, minLines = 3)
            HoraryTextField(stringResource(R.string.horary_label_notes), resultNotes, { resultNotes = it }, minLines = 2)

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

            Button(
                onClick = {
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
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    stringResource(if (isEditMode) R.string.action_update else R.string.action_save),
                    color = colors.background,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoraryEditTopBar(isEditMode: Boolean, onBack: () -> Unit) {
    val colors = AstroTheme.colors
    TopAppBar(
        title = {
            Text(
                stringResource(if (isEditMode) R.string.horary_title_edit else R.string.horary_title_add),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = colors.textPrimary)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            titleContentColor = colors.textPrimary,
            navigationIconContentColor = colors.textPrimary
        )
    )
}

@Composable
private fun HoraryTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = false,
    minLines: Int = 1
) {
    val colors = AstroTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = colors.textSecondary) },
        singleLine = singleLine,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accentPrimary, unfocusedBorderColor = colors.border)
    )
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
