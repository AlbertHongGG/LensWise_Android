package com.lenswise.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.lenswise.app.core.storage.SettingsPreferencesDataSource
import com.lenswise.app.domain.model.location.LocationPreconditionStatus
import com.lenswise.app.domain.model.location.RecordLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * 基於 Android 原生 LocationManagerCompat 的非阻塞定位服務 (無 Google Play Services 依賴)。
 *
 * 1. 快速守門：未開設定、無權限、未開系統 GPS 時 0ms 直接返回。
 * 2. 新鮮快取優先：優先取用 2 分鐘內且精度 < 150m 的系統快取座標。
 * 3. 單次取位 + 2.5 秒硬逾時：逾時自動取消硬體定位請求，絕不拖慢掃描保存。
 */
class AndroidLocationService(
    private val appContext: Context,
    private val preferencesDataSource: SettingsPreferencesDataSource
) : LocationService {

    companion object {
        private const val CACHE_MAX_AGE_MS = 120_000L
        private const val CACHE_MAX_ACCURACY_METERS = 150f
        private const val SINGLE_FIX_TIMEOUT_MS = 2_500L
    }

    private val locationManager: LocationManager? by lazy {
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    override fun checkPrecondition(): LocationPreconditionStatus {
        if (!preferencesDataSource.isLocationTaggingEnabled()) {
            return LocationPreconditionStatus.DISABLED
        }
        if (!hasLocationPermission()) {
            return LocationPreconditionStatus.PERMISSION_REQUIRED
        }
        val lm = locationManager ?: return LocationPreconditionStatus.GPS_DISABLED
        if (!LocationManagerCompat.isLocationEnabled(lm)) {
            return LocationPreconditionStatus.GPS_DISABLED
        }
        return LocationPreconditionStatus.READY
    }

    override suspend fun captureCurrentLocation(): RecordLocation? = withContext(Dispatchers.IO) {
        if (checkPrecondition() != LocationPreconditionStatus.READY) {
            return@withContext null
        }
        val lm = locationManager ?: return@withContext null

        val freshCached = findFreshLastKnownLocation(lm)
        if (freshCached != null) {
            return@withContext RecordLocation(freshCached.latitude, freshCached.longitude)
        }

        val current = requestSingleLocationWithTimeout(lm)
        current?.let { RecordLocation(it.latitude, it.longitude) }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    private fun findFreshLastKnownLocation(lm: LocationManager): Location? {
        val now = System.currentTimeMillis()
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }

        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching {
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            }.getOrNull() ?: continue

            val ageMs = now - loc.time
            val isFresh = ageMs in 0..CACHE_MAX_AGE_MS
            val isAccurate = !loc.hasAccuracy() || loc.accuracy <= CACHE_MAX_ACCURACY_METERS
            if (isFresh && isAccurate) {
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocationWithTimeout(lm: LocationManager): Location? {
        val provider = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false) ->
                LocationManager.FUSED_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            else -> return null
        }

        return withTimeoutOrNull(SINGLE_FIX_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }

                runCatching {
                    LocationManagerCompat.getCurrentLocation(
                        lm,
                        provider,
                        signal,
                        Dispatchers.IO.asExecutor()
                    ) { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                }.onFailure {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }
}
