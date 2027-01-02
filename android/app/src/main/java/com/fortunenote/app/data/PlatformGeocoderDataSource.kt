package com.fortunenote.app.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class PlatformGeocoderDataSource(
    private val appContext: Context
) : OnlineLocationProvider {
    override suspend fun search(query: String): Result<List<CachedLocation>> {
        if (!Geocoder.isPresent()) {
            return Result.failure(IllegalStateException("Geocoder service unavailable"))
        }
        val geocoder = Geocoder(appContext, Locale.getDefault())
        return try {
            val addresses = fetchAddresses(geocoder, query)
            val now = System.currentTimeMillis()
            val parsed = addresses.mapNotNull { addr -> toCachedLocation(query, addr, now) }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchAddresses(geocoder: Geocoder, query: String): List<Address> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(query, 5, object : Geocoder.GeocodeListener {
                    override fun onGeocode(results: MutableList<Address>) {
                        if (cont.isActive) cont.resume(results)
                    }

                    override fun onError(errorMessage: String?) {
                        if (cont.isActive) cont.resume(emptyList())
                    }
                })
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 5) ?: emptyList()
        }
    }

    private fun toCachedLocation(query: String, addr: Address, now: Long): CachedLocation? {
        if (!addr.hasLatitude() || !addr.hasLongitude()) return null
        val lat = addr.latitude
        val lon = addr.longitude
        if (!isValidCoordinate(lat, lon)) return null

        var line = normalizeLocationAddressLine(addr.getAddressLine(0).orEmpty())
        if (line.isEmpty()) {
            line = listOfNotNull(
                addr.adminArea,
                addr.subAdminArea,
                addr.locality,
                addr.subLocality,
                addr.thoroughfare,
                addr.featureName
            ).distinct().joinToString(" ")
        }
        return if (line.isNotEmpty()) CachedLocation(query, line, lat, lon, now) else null
    }
}
