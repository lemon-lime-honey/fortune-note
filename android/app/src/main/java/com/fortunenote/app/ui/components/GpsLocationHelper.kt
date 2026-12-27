package com.fortunenote.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.fortunenote.app.R
import java.util.concurrent.atomic.AtomicBoolean

private const val LAST_KNOWN_MAX_AGE_MS = 5 * 60 * 1000L
private const val GPS_TIMEOUT_MS = 15_000L

class GpsRequestHandle(
    private val signal: CancellationSignal,
    private val cleanup: () -> Unit
) {
    fun cancel() {
        cleanup()
        signal.cancel()
    }
}

data class GpsLocationRequesterState(
    val isFetching: Boolean,
    val requestLocation: () -> Unit
)

@Composable
fun rememberGpsLocationRequester(
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit,
    onPermissionDenied: () -> Unit = {}
): GpsLocationRequesterState {
    val context = LocalContext.current
    val latestOnSuccess by rememberUpdatedState(onSuccess)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnDenied by rememberUpdatedState(onPermissionDenied)

    var isFetching by remember { mutableStateOf(false) }
    var activeHandle by remember { mutableStateOf<GpsRequestHandle?>(null) }

    DisposableEffect(Unit) {
        onDispose { activeHandle?.cancel() }
    }

    fun startFetch() {
        activeHandle?.cancel()
        isFetching = true
        activeHandle = fetchCurrentGpsLocation(
            context = context,
            onSuccess = { lat, lon ->
                activeHandle = null
                isFetching = false
                latestOnSuccess(lat, lon)
            },
            onError = { msg ->
                activeHandle = null
                isFetching = false
                latestOnError(msg)
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) startFetch() else latestOnDenied()
    }

    val requestFn = {
        if (!isFetching) {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                startFetch()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    return GpsLocationRequesterState(isFetching = isFetching, requestLocation = requestFn)
}

fun fetchCurrentGpsLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit
): GpsRequestHandle? {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager == null) {
        onError(context.getString(R.string.err_gps_service_unavailable))
        return null
    }
    return try {
        val providers = candidateLocationProviders()
        val bestCached = findBestCachedLocation(locationManager, providers)
        if (bestCached != null && (System.currentTimeMillis() - bestCached.time) <= LAST_KNOWN_MAX_AGE_MS) {
            onSuccess(bestCached.latitude, bestCached.longitude)
            return null
        }
        val activeProvider = resolveActiveProvider(locationManager, providers)
        if (activeProvider == null) {
            if (bestCached != null) onSuccess(bestCached.latitude, bestCached.longitude)
            else onError(context.getString(R.string.err_gps_provider_disabled))
            return null
        }
        requestLiveLocationWithTimeout(context, locationManager, activeProvider, bestCached, onSuccess, onError)
    } catch (e: SecurityException) {
        onError(
            context.getString(
                R.string.err_gps_permission_fmt,
                e.localizedMessage ?: context.getString(R.string.err_unknown)
            )
        )
        null
    } catch (e: Exception) {
        onError(
            context.getString(
                R.string.err_gps_lookup_fmt,
                e.localizedMessage ?: context.getString(R.string.err_unknown)
            )
        )
        null
    }
}

private fun candidateLocationProviders(): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(LocationManager.FUSED_PROVIDER)
    }
    add(LocationManager.GPS_PROVIDER)
    add(LocationManager.NETWORK_PROVIDER)
}

private fun findBestCachedLocation(locationManager: LocationManager, providers: List<String>): Location? {
    var bestCached: Location? = null
    for (provider in providers + LocationManager.PASSIVE_PROVIDER) {
        val loc = try {
            locationManager.getLastKnownLocation(provider)
        } catch (_: Exception) {
            null
        }
        if (loc != null && (bestCached == null || loc.time > bestCached.time)) {
            bestCached = loc
        }
    }
    return bestCached
}

private fun resolveActiveProvider(locationManager: LocationManager, providers: List<String>): String? =
    providers.firstOrNull { provider ->
        try {
            locationManager.isProviderEnabled(provider)
        } catch (_: Exception) {
            false
        }
    }

private fun requestLiveLocationWithTimeout(
    context: Context,
    locationManager: LocationManager,
    provider: String,
    bestCached: Location?,
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit
): GpsRequestHandle {
    val settled = AtomicBoolean(false)
    val signal = CancellationSignal()
    val mainHandler = Handler(Looper.getMainLooper())
    val timeoutTask = Runnable {
        if (signal.isCanceled || !settled.compareAndSet(false, true)) return@Runnable
        signal.cancel()
        if (bestCached != null) onSuccess(bestCached.latitude, bestCached.longitude)
        else onError(context.getString(R.string.err_gps_timeout))
    }
    mainHandler.postDelayed(timeoutTask, GPS_TIMEOUT_MS)

    LocationManagerCompat.getCurrentLocation(
        locationManager,
        provider,
        signal,
        ContextCompat.getMainExecutor(context)
    ) { location ->
        if (signal.isCanceled || !settled.compareAndSet(false, true)) return@getCurrentLocation
        mainHandler.removeCallbacks(timeoutTask)
        when {
            location != null -> onSuccess(location.latitude, location.longitude)
            bestCached != null -> onSuccess(bestCached.latitude, bestCached.longitude)
            else -> onError(context.getString(R.string.err_gps_unavailable))
        }
    }

    return GpsRequestHandle(signal) {
        settled.set(true)
        mainHandler.removeCallbacks(timeoutTask)
    }
}
