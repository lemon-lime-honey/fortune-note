package com.fortunenote.app.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.fortunenote.app.data.CreateProfileRequest
import com.fortunenote.app.data.DEFAULT_BIRTH_DAY
import com.fortunenote.app.data.DEFAULT_BIRTH_HOUR
import com.fortunenote.app.data.DEFAULT_BIRTH_MINUTE
import com.fortunenote.app.data.DEFAULT_BIRTH_MONTH
import com.fortunenote.app.data.DEFAULT_BIRTH_SECOND
import com.fortunenote.app.data.DEFAULT_BIRTH_YEAR
import com.fortunenote.app.data.DateTimeFormFields
import com.fortunenote.app.data.LocationSearcher
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.buildValidatedFormRequest
import com.fortunenote.app.ui.components.AstroEditTopBar
import com.fortunenote.app.ui.components.AstroOutlinedTextField
import com.fortunenote.app.ui.components.AstroPrimarySaveButton
import com.fortunenote.app.ui.components.DateInputRow
import com.fortunenote.app.ui.components.LocationPicker
import com.fortunenote.app.ui.components.TimeInputRow
import com.fortunenote.app.ui.theme.AstroTheme

private data class ProfileFormDraft(
    val name: String,
    val isMale: Boolean,
    val fields: DateTimeFormFields,
    val latitude: Double?,
    val longitude: Double?,
    val isCoordinateInputValid: Boolean,
    val notes: String
)

private fun buildProfileRequest(
    context: Context,
    draft: ProfileFormDraft
): Result<CreateProfileRequest> = buildValidatedFormRequest(
    context = context,
    rawPrimaryText = draft.name,
    requiredErrorResId = R.string.err_name_required,
    isCoordinateInputValid = draft.isCoordinateInputValid,
    fields = draft.fields,
    latitude = draft.latitude,
    longitude = draft.longitude
) { trimmedName, dt ->
    CreateProfileRequest(
        name = trimmedName,
        gender = if (draft.isMale) "male" else "female",
        birthYear = dt.year,
        birthMonth = dt.month,
        birthDay = dt.day,
        birthHour = dt.hour,
        birthMinute = dt.minute,
        birthSecond = dt.second,
        latitude = dt.latitude,
        longitude = dt.longitude,
        timezoneId = null,
        notes = draft.notes.trim()
    )
}

@Composable
fun ProfileEditScreen(
    initialProfile: ProfileDto? = null,
    locationSearcher: LocationSearcher,
    onBack: () -> Unit,
    onSave: (CreateProfileRequest) -> Unit
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    var name by remember(initialProfile) { mutableStateOf(initialProfile?.name ?: "") }
    var isMale by remember(initialProfile) { mutableStateOf(initialProfile?.gender != "female") }
    var yearStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthYear?.toString() ?: DEFAULT_BIRTH_YEAR) }
    var monthStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthMonth?.toString() ?: DEFAULT_BIRTH_MONTH) }
    var dayStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthDay?.toString() ?: DEFAULT_BIRTH_DAY) }
    var hourStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthHour?.toString() ?: DEFAULT_BIRTH_HOUR) }
    var minuteStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthMinute?.toString() ?: DEFAULT_BIRTH_MINUTE) }
    var secondStr by remember(initialProfile) { mutableStateOf(initialProfile?.birthSecond?.toInt()?.toString() ?: DEFAULT_BIRTH_SECOND) }
    var latitude by remember(initialProfile) { mutableStateOf(initialProfile?.latitude) }
    var longitude by remember(initialProfile) { mutableStateOf(initialProfile?.longitude) }
    var isCoordinateInputValid by remember { mutableStateOf(true) }
    var notes by remember(initialProfile) { mutableStateOf(initialProfile?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val isEditMode = initialProfile != null
    val title = stringResource(if (isEditMode) R.string.profile_title_edit else R.string.profile_title_add)

    Scaffold(
        topBar = { AstroEditTopBar(title = title, onBack = onBack) },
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
            AstroOutlinedTextField(stringResource(R.string.profile_label_name), name, { name = it }, singleLine = true)
            GenderSelectorRow(isMale = isMale, onSelect = { isMale = it })
            Text(stringResource(R.string.profile_label_birth_date), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            DateInputRow(yearStr, monthStr, dayStr, { yearStr = it }, { monthStr = it }, { dayStr = it })
            Text(stringResource(R.string.profile_label_birth_time), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            TimeInputRow(hourStr, minuteStr, secondStr, { hourStr = it }, { minuteStr = it }, { secondStr = it })
            LocationPicker(
                latitude = latitude,
                longitude = longitude,
                locationSearcher = locationSearcher,
                onLocationChanged = { lat, lon -> latitude = lat; longitude = lon },
                onValidationChanged = { isCoordinateInputValid = it }
            )
            AstroOutlinedTextField(stringResource(R.string.profile_label_notes), notes, { notes = it }, minLines = 2)
            validationError?.let { err ->
                Text(err, color = colors.crimsonAlert, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            AstroPrimarySaveButton(isEditMode = isEditMode) {
                val draft = ProfileFormDraft(
                    name = name,
                    isMale = isMale,
                    fields = DateTimeFormFields(yearStr, monthStr, dayStr, hourStr, minuteStr, secondStr, allowBlankSecond = true),
                    latitude = latitude,
                    longitude = longitude,
                    isCoordinateInputValid = isCoordinateInputValid,
                    notes = notes
                )
                buildProfileRequest(context, draft)
                    .onSuccess { validationError = null; onSave(it) }
                    .onFailure { validationError = it.message }
            }
        }
    }
}

@Composable
private fun GenderSelectorRow(isMale: Boolean, onSelect: (Boolean) -> Unit) {
    val colors = AstroTheme.colors
    val maleLabel = stringResource(R.string.profile_gender_male)
    val femaleLabel = stringResource(R.string.profile_gender_female)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(true to maleLabel, false to femaleLabel).forEach { (maleOption, label) ->
            val selected = isMale == maleOption
            Button(
                onClick = { onSelect(maleOption) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) colors.accentPrimary else colors.surface,
                    contentColor = if (selected) colors.background else colors.textPrimary
                ),
                border = BorderStroke(1.dp, if (selected) colors.accentPrimary else colors.border),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
