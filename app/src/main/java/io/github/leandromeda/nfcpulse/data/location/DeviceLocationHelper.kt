package io.github.leandromeda.nfcpulse.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DeviceLocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val isLastKnownFallback: Boolean = false,
    val formattedAddress: String? = null,
    val shortLabel: String? = null
) {
    val latText: String get() = DeviceLocationHelper.formatCoordinate(latitude)
    val lonText: String get() = DeviceLocationHelper.formatCoordinate(longitude)
    val coordsText: String get() = "$latText, $lonText"
}

sealed interface DeviceLocationResult {
    data class Success(val fix: DeviceLocationFix) : DeviceLocationResult
    data object PermissionRequired : DeviceLocationResult
    data object LocationDisabled : DeviceLocationResult
    data class Error(val message: String) : DeviceLocationResult
}

object DeviceLocationHelper {

    val requiredPermissions: Array<String> = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.6f", value)

    suspend fun fetchCurrentLocation(
        context: Context,
        resolveAddress: Boolean = true
    ): DeviceLocationResult {
        if (!hasLocationPermission(context)) {
            return DeviceLocationResult.PermissionRequired
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return DeviceLocationResult.Error("Serviço de localização indisponível neste dispositivo.")

        if (!LocationManagerCompat.isLocationEnabled(lm)) {
            return DeviceLocationResult.LocationDisabled
        }

        val fresh = requestBestFreshLocation(context, lm)
        val (location, isFallback) = if (fresh != null) {
            fresh to false
        } else {
            val cached = bestLastKnownLocation(lm)
            if (cached != null) cached to true else null to false
        }

        if (location == null) {
            return DeviceLocationResult.Error(
                "Não foi possível obter sinal GPS agora. Vá para um local mais aberto e tente novamente."
            )
        }

        val (fullAddress, shortLabel) = if (resolveAddress) {
            reverseGeocode(context, location.latitude, location.longitude)
        } else {
            null to null
        }

        return DeviceLocationResult.Success(
            DeviceLocationFix(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = location.accuracy,
                provider = location.provider ?: "gps",
                isLastKnownFallback = isFallback,
                formattedAddress = fullAddress,
                shortLabel = shortLabel
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestBestFreshLocation(
        context: Context,
        lm: LocationManager
    ): Location? {
        fun providerEnabled(provider: String): Boolean =
            runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            providerEnabled(LocationManager.FUSED_PROVIDER)
        ) {
            val fused = requestSingleFix(context, lm, LocationManager.FUSED_PROVIDER, 8_000L)
            if (fused != null) return fused
        }

        val gpsEnabled = providerEnabled(LocationManager.GPS_PROVIDER)
        val netEnabled = providerEnabled(LocationManager.NETWORK_PROVIDER)

        return when {
            gpsEnabled && netEnabled -> coroutineScope {
                val gpsDeferred = async {
                    requestSingleFix(context, lm, LocationManager.GPS_PROVIDER, 9_000L)
                }
                val netDeferred = async {
                    requestSingleFix(context, lm, LocationManager.NETWORK_PROVIDER, 5_000L)
                }
                // Wait briefly for GPS first; if GPS takes too long indoors, accept Network fix.
                val quickGps = withTimeoutOrNull(3_500L) { gpsDeferred.await() }
                if (quickGps != null) {
                    netDeferred.cancel()
                    quickGps
                } else {
                    val netFix = netDeferred.await()
                    if (netFix != null) {
                        val finalGps = withTimeoutOrNull(2_000L) { gpsDeferred.await() }
                        gpsDeferred.cancel()
                        finalGps ?: netFix
                    } else {
                        gpsDeferred.await()
                    }
                }
            }
            gpsEnabled -> requestSingleFix(context, lm, LocationManager.GPS_PROVIDER, 10_000L)
            netEnabled -> requestSingleFix(context, lm, LocationManager.NETWORK_PROVIDER, 6_000L)
            else -> null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        lm: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? = withTimeoutOrNull(timeoutMs) {
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    lm,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun bestLastKnownLocation(lm: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        val candidates = providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
        if (candidates.isEmpty()) return null
        val newestTime = candidates.maxOf { it.time }
        val recent = candidates.filter { newestTime - it.time <= 120_000L }
        return recent.minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
            ?: candidates.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocode(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Pair<String?, String?> {
        if (!Geocoder.isPresent()) return null to null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = withTimeoutOrNull(4_500L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    }.getOrNull()
                }
            }
        }
        if (address == null) return null to null

        val line0 = address.getAddressLine(0)?.trim()?.takeIf { it.isNotBlank() }
        val full = line0 ?: formatAddressParts(
            street = address.thoroughfare,
            number = address.subThoroughfare,
            neighborhood = address.subLocality,
            city = address.locality ?: address.subAdminArea,
            state = address.adminArea,
            postalCode = address.postalCode,
            country = address.countryName
        )
        val short = formatShortPlaceLabel(
            featureName = address.featureName,
            street = address.thoroughfare,
            number = address.subThoroughfare,
            neighborhood = address.subLocality,
            city = address.locality ?: address.subAdminArea
        )
        return full to short
    }

    internal fun formatAddressParts(
        street: String?,
        number: String?,
        neighborhood: String?,
        city: String?,
        state: String?,
        postalCode: String?,
        country: String?
    ): String? {
        val streetLine = listOfNotNull(
            street?.trim()?.takeIf { it.isNotBlank() },
            number?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(", ")

        val cityState = listOfNotNull(
            city?.trim()?.takeIf { it.isNotBlank() },
            state?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" - ")

        val combined = listOfNotNull(
            streetLine.takeIf { it.isNotBlank() },
            neighborhood?.trim()?.takeIf { it.isNotBlank() && it != street },
            cityState.takeIf { it.isNotBlank() },
            postalCode?.trim()?.takeIf { it.isNotBlank() },
            country?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(", ")

        return combined.takeIf { it.isNotBlank() }
    }

    internal fun formatShortPlaceLabel(
        featureName: String?,
        street: String?,
        number: String?,
        neighborhood: String?,
        city: String?
    ): String? {
        val cleanStreet = street?.trim()?.takeIf { it.isNotBlank() }
        val cleanNum = number?.trim()?.takeIf { it.isNotBlank() }
        if (cleanStreet != null) {
            return if (cleanNum != null) "$cleanStreet, $cleanNum" else cleanStreet
        }
        val cleanFeature = featureName?.trim()?.takeIf { it.isNotBlank() }
        val cleanNeighborhood = neighborhood?.trim()?.takeIf { it.isNotBlank() }
        val cleanCity = city?.trim()?.takeIf { it.isNotBlank() }
        return listOfNotNull(
            cleanFeature ?: cleanNeighborhood,
            cleanCity?.takeIf { it != cleanFeature && it != cleanNeighborhood }
        ).joinToString(", ").takeIf { it.isNotBlank() }
    }
}
