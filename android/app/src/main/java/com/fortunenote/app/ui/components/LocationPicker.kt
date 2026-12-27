package com.fortunenote.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.appContainer
import com.fortunenote.app.data.LocationSearchRepository
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale
import kotlin.math.abs

@Composable
fun LocationPicker(
    latitude: Double?,
    longitude: Double?,
    onLocationChanged: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
    locationSearchRepository: LocationSearchRepository = LocalContext.current.appContainer().locationSearchRepository,
    onValidationChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    var showManualEdit by remember { mutableStateOf(false) }

    var latStr by remember { mutableStateOf(latitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty()) }
    var lonStr by remember { mutableStateOf(longitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty()) }

    LaunchedEffect(latitude) {
        if (latitude != null) {
            val current = latStr.trim().toDoubleOrNull()
            if (current == null || abs(current - latitude) > 1e-6) {
                latStr = String.format(Locale.US, "%.4f", latitude)
            }
        }
    }
    LaunchedEffect(longitude) {
        if (longitude != null) {
            val current = lonStr.trim().toDoubleOrNull()
            if (current == null || abs(current - longitude) > 1e-6) {
                lonStr = String.format(Locale.US, "%.4f", longitude)
            }
        }
    }

    val parsedLat = latStr.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val parsedLon = lonStr.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
    val isManualInputValid = !showManualEdit || (parsedLat != null && parsedLon != null)
    LaunchedEffect(isManualInputValid) { onValidationChanged(isManualInputValid) }

    val gps = rememberGpsLocationRequester(
        onSuccess = { lat, lon ->
            onLocationChanged(lat, lon)
            Toast.makeText(context, context.getString(R.string.location_gps_success_fmt, lat, lon), Toast.LENGTH_SHORT).show()
        },
        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() },
        onPermissionDenied = {
            Toast.makeText(context, context.getString(R.string.location_gps_permission_denied), Toast.LENGTH_SHORT).show()
        }
    )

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
                text = if (latitude != null && longitude != null) {
                    stringResource(R.string.location_current_fmt, latitude, longitude)
                } else {
                    stringResource(R.string.location_unset)
                },
                color = if (latitude != null && longitude != null) colors.textSecondary else colors.crimsonAlert,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            LocationActionButtons(
                isFetchingGps = gps.isFetching,
                onSearchClick = { showDialog = true },
                onGpsClick = gps.requestLocation
            )

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = {
                    showManualEdit = !showManualEdit
                    if (!showManualEdit) {
                        latStr = latitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty()
                        lonStr = longitude?.let { String.format(Locale.US, "%.4f", it) }.orEmpty()
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = stringResource(if (showManualEdit) R.string.location_manual_close else R.string.location_manual_open),
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }

            if (showManualEdit) {
                Spacer(modifier = Modifier.height(4.dp))
                ManualCoordinateInputs(
                    latStr = latStr,
                    lonStr = lonStr,
                    isLatInvalid = parsedLat == null,
                    isLonInvalid = parsedLon == null,
                    onLatChange = { filtered ->
                        latStr = filtered
                        val validLat = filtered.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
                        val validLon = lonStr.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: longitude
                        if (validLat != null && validLon != null) onLocationChanged(validLat, validLon)
                    },
                    onLonChange = { filtered ->
                        lonStr = filtered
                        val validLon = filtered.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
                        val validLat = latStr.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: latitude
                        if (validLat != null && validLon != null) onLocationChanged(validLat, validLon)
                    }
                )
            }
        }
    }

    if (showDialog) {
        LocationSearchDialog(
            searchRepository = locationSearchRepository,
            onLocationSelected = { lat, lon ->
                onLocationChanged(lat, lon)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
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
