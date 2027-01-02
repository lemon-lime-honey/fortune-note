package com.fortunenote.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.LocationSearcher
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale
import kotlin.math.abs

private fun formatCoordInput(value: Double?): String =
    value?.let { String.format(Locale.US, "%.4f", it) }.orEmpty()

private class LocationCoordinateDraftState(
    initialLat: Double?,
    initialLon: Double?
) {
    var showDialog by mutableStateOf(false)
    var showManualEdit by mutableStateOf(false)
    var latStr by mutableStateOf(formatCoordInput(initialLat))
    var lonStr by mutableStateOf(formatCoordInput(initialLon))

    val parsedLat: Double?
        get() = latStr.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }

    val parsedLon: Double?
        get() = lonStr.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }

    val isManualInputValid: Boolean
        get() = !showManualEdit || (parsedLat != null && parsedLon != null)

    fun syncLatitude(latitude: Double?) {
        if (latitude != null) {
            val current = latStr.trim().toDoubleOrNull()
            if (current == null || abs(current - latitude) > 1e-6) {
                latStr = formatCoordInput(latitude)
            }
        }
    }

    fun syncLongitude(longitude: Double?) {
        if (longitude != null) {
            val current = lonStr.trim().toDoubleOrNull()
            if (current == null || abs(current - longitude) > 1e-6) {
                lonStr = formatCoordInput(longitude)
            }
        }
    }

    fun toggleManualEdit(latitude: Double?, longitude: Double?) {
        showManualEdit = !showManualEdit
        if (!showManualEdit) {
            latStr = formatCoordInput(latitude)
            lonStr = formatCoordInput(longitude)
        }
    }

    fun updateLat(filtered: String, fallbackLon: Double?, onLocationChanged: (Double, Double) -> Unit) {
        latStr = filtered
        val validLat = filtered.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
        val validLon = parsedLon ?: fallbackLon
        if (validLat != null && validLon != null) onLocationChanged(validLat, validLon)
    }

    fun updateLon(filtered: String, fallbackLat: Double?, onLocationChanged: (Double, Double) -> Unit) {
        lonStr = filtered
        val validLon = filtered.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
        val validLat = parsedLat ?: fallbackLat
        if (validLat != null && validLon != null) onLocationChanged(validLat, validLon)
    }
}

@Composable
fun LocationPicker(
    latitude: Double?,
    longitude: Double?,
    locationSearcher: LocationSearcher,
    onLocationChanged: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
    gpsRequester: GpsLocationRequesterState? = null,
    onValidationChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val draft = remember { LocationCoordinateDraftState(latitude, longitude) }

    LaunchedEffect(latitude) { draft.syncLatitude(latitude) }
    LaunchedEffect(longitude) { draft.syncLongitude(longitude) }
    LaunchedEffect(draft.isManualInputValid) { onValidationChanged(draft.isManualInputValid) }

    val gps = gpsRequester ?: rememberGpsLocationRequester(
        onSuccess = { lat, lon ->
            onLocationChanged(lat, lon)
            Toast.makeText(context, context.getString(R.string.location_gps_success_fmt, lat, lon), Toast.LENGTH_SHORT).show()
        },
        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
        onPermissionDenied = {
            Toast.makeText(context, context.getString(R.string.location_gps_permission_denied), Toast.LENGTH_SHORT).show()
        }
    )

    LocationPickerCard(
        latitude = latitude,
        longitude = longitude,
        draft = draft,
        isFetchingGps = gps.isFetching,
        onGpsClick = gps.requestLocation,
        onLocationChanged = onLocationChanged,
        modifier = modifier
    )

    if (draft.showDialog) {
        LocationSearchDialog(
            searchRepository = locationSearcher,
            onLocationSelected = { lat, lon ->
                onLocationChanged(lat, lon)
                draft.showDialog = false
            },
            onDismiss = { draft.showDialog = false }
        )
    }
}

@Composable
private fun LocationPickerCard(
    latitude: Double?,
    longitude: Double?,
    draft: LocationCoordinateDraftState,
    isFetchingGps: Boolean,
    onGpsClick: () -> Unit,
    onLocationChanged: (Double, Double) -> Unit,
    modifier: Modifier
) {
    val colors = AstroTheme.colors
    val hasCoords = latitude != null && longitude != null
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.location_title), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (hasCoords) stringResource(R.string.location_current_fmt, latitude!!, longitude!!) else stringResource(R.string.location_unset),
                color = if (hasCoords) colors.textSecondary else colors.crimsonAlert,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            LocationActionButtons(
                isFetchingGps = isFetchingGps,
                onSearchClick = { draft.showDialog = true },
                onGpsClick = onGpsClick
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { draft.toggleManualEdit(latitude, longitude) },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = stringResource(if (draft.showManualEdit) R.string.location_manual_close else R.string.location_manual_open),
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
            if (draft.showManualEdit) {
                Spacer(modifier = Modifier.height(4.dp))
                ManualCoordinateInputs(
                    latStr = draft.latStr,
                    lonStr = draft.lonStr,
                    isLatInvalid = draft.parsedLat == null,
                    isLonInvalid = draft.parsedLon == null,
                    onLatChange = { filtered -> draft.updateLat(filtered, longitude, onLocationChanged) },
                    onLonChange = { filtered -> draft.updateLon(filtered, latitude, onLocationChanged) }
                )
            }
        }
    }
}

@Composable
private fun LocationActionButtons(
    isFetchingGps: Boolean,
    onSearchClick: () -> Unit,
    onGpsClick: () -> Unit
) {
    val colors = AstroTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onSearchClick,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = colors.celestialBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.location_btn_search), color = colors.textPrimary, fontSize = 13.sp)
        }

        OutlinedButton(
            onClick = onGpsClick,
            enabled = !isFetchingGps,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(8.dp)
        ) {
            if (isFetchingGps) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = colors.vedicGreen, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.GpsFixed, contentDescription = null, tint = colors.vedicGreen, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                stringResource(if (isFetchingGps) R.string.location_btn_gps_fetching else R.string.location_btn_gps),
                color = colors.textPrimary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ManualCoordinateInputs(
    latStr: String,
    lonStr: String,
    isLatInvalid: Boolean,
    isLonInvalid: Boolean,
    onLatChange: (String) -> Unit,
    onLonChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CoordinateInputField(
            value = latStr,
            label = stringResource(R.string.location_label_lat),
            errorHint = stringResource(R.string.location_hint_lat),
            isError = isLatInvalid,
            imeAction = ImeAction.Next,
            onFilteredChange = onLatChange,
            modifier = Modifier.weight(1f)
        )
        CoordinateInputField(
            value = lonStr,
            label = stringResource(R.string.location_label_lon),
            errorHint = stringResource(R.string.location_hint_lon),
            isError = isLonInvalid,
            imeAction = ImeAction.Done,
            onFilteredChange = onLonChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CoordinateInputField(
    value: String,
    label: String,
    errorHint: String,
    isError: Boolean,
    imeAction: ImeAction,
    onFilteredChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onFilteredChange(raw.filter { it.isDigit() || it == '.' || it == '-' || it == '+' })
        },
        label = { Text(label) },
        isError = isError,
        supportingText = if (isError) { { Text(errorHint, fontSize = 11.sp) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = imeAction),
        modifier = modifier,
        singleLine = true
    )
}
