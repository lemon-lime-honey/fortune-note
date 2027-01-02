package com.fortunenote.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.DateTimeCoordsDraft
import com.fortunenote.app.data.DateTimeFormFields
import com.fortunenote.app.data.LocationSearcher
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar

class EventDateTimeGeoFormState(
    initialFields: DateTimeFormFields,
    initialLatitude: Double? = null,
    initialLongitude: Double? = null
) {
    var yearStr by mutableStateOf(initialFields.yearStr)
    var monthStr by mutableStateOf(initialFields.monthStr)
    var dayStr by mutableStateOf(initialFields.dayStr)
    var hourStr by mutableStateOf(initialFields.hourStr)
    var minuteStr by mutableStateOf(initialFields.minuteStr)
    var secondStr by mutableStateOf(initialFields.secondStr)
    private val allowBlankSecond: Boolean = initialFields.allowBlankSecond
    var latitude by mutableStateOf(initialLatitude)
    var longitude by mutableStateOf(initialLongitude)
    var isCoordinateInputValid by mutableStateOf(true)
    var validationError by mutableStateOf<String?>(null)

    fun applyCalendar(cal: Calendar) {
        yearStr = cal.get(Calendar.YEAR).toString()
        monthStr = (cal.get(Calendar.MONTH) + 1).toString()
        dayStr = cal.get(Calendar.DAY_OF_MONTH).toString()
        hourStr = cal.get(Calendar.HOUR_OF_DAY).toString()
        minuteStr = cal.get(Calendar.MINUTE).toString()
        secondStr = cal.get(Calendar.SECOND).toString()
    }

    fun toCoordsDraft(): DateTimeCoordsDraft = DateTimeCoordsDraft(
        fields = DateTimeFormFields(
            yearStr = yearStr,
            monthStr = monthStr,
            dayStr = dayStr,
            hourStr = hourStr,
            minuteStr = minuteStr,
            secondStr = secondStr,
            allowBlankSecond = allowBlankSecond
        ),
        latitude = latitude,
        longitude = longitude,
        isCoordinateInputValid = isCoordinateInputValid
    )
}

@Composable
private fun NumericSegmentField(
    value: String,
    labelResId: Int,
    imeAction: ImeAction,
    modifier: Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelResId)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        modifier = modifier,
        singleLine = true
    )
}

@Composable
fun DateInputRow(
    yearStr: String,
    monthStr: String,
    dayStr: String,
    onYearChange: (String) -> Unit,
    onMonthChange: (String) -> Unit,
    onDayChange: (String) -> Unit,
    spacing: Dp = 8.dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
        NumericSegmentField(yearStr, R.string.label_year, ImeAction.Next, Modifier.weight(1.2f), onYearChange)
        NumericSegmentField(monthStr, R.string.label_month, ImeAction.Next, Modifier.weight(1f), onMonthChange)
        NumericSegmentField(dayStr, R.string.label_day, ImeAction.Next, Modifier.weight(1f), onDayChange)
    }
}

@Composable
fun TimeInputRow(
    hourStr: String,
    minuteStr: String,
    secondStr: String,
    onHourChange: (String) -> Unit,
    onMinuteChange: (String) -> Unit,
    onSecondChange: (String) -> Unit,
    spacing: Dp = 8.dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
        NumericSegmentField(hourStr, R.string.label_hour, ImeAction.Next, Modifier.weight(1f), onHourChange)
        NumericSegmentField(minuteStr, R.string.label_minute, ImeAction.Next, Modifier.weight(1f), onMinuteChange)
        NumericSegmentField(secondStr, R.string.label_second, ImeAction.Done, Modifier.weight(1f), onSecondChange)
    }
}

@Composable
fun EventDateTimeLocationSection(
    state: EventDateTimeGeoFormState,
    locationSearcher: LocationSearcher,
    dateHeaderLabel: String,
    timeHeaderLabel: String? = null,
    rowSpacing: Dp = 8.dp,
    gpsRequester: GpsLocationRequesterState? = null
) {
    val colors = AstroTheme.colors
    Text(dateHeaderLabel, color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    DateInputRow(
        yearStr = state.yearStr,
        monthStr = state.monthStr,
        dayStr = state.dayStr,
        onYearChange = { state.yearStr = it },
        onMonthChange = { state.monthStr = it },
        onDayChange = { state.dayStr = it },
        spacing = rowSpacing
    )
    if (timeHeaderLabel != null) {
        Text(timeHeaderLabel, color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
    TimeInputRow(
        hourStr = state.hourStr,
        minuteStr = state.minuteStr,
        secondStr = state.secondStr,
        onHourChange = { state.hourStr = it },
        onMinuteChange = { state.minuteStr = it },
        onSecondChange = { state.secondStr = it },
        spacing = rowSpacing
    )
    LocationPicker(
        latitude = state.latitude,
        longitude = state.longitude,
        locationSearcher = locationSearcher,
        onLocationChanged = { lat, lon -> state.latitude = lat; state.longitude = lon },
        gpsRequester = gpsRequester,
        onValidationChanged = { state.isCoordinateInputValid = it }
    )
    state.validationError?.let { err ->
        Text(
            text = err,
            color = colors.crimsonAlert,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
