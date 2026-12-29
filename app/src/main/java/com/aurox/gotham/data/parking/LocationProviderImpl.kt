package com.aurox.gotham.data.parking

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.parking.LocationProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class LocationProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LocationProvider {

    @SuppressLint("MissingPermission")
    override suspend fun current(): Coordinates? {
        val manager = context.getSystemService(LocationManager::class.java)
        val enabled = manager.getProviders(true)
        val provider = listOfNotNull(
            LocationManager.FUSED_PROVIDER.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).firstOrNull { it in enabled } ?: return null
        return withTimeoutOrNull(TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    null as CancellationSignal?,
                    ContextCompat.getMainExecutor(context)
                ) { fix -> continuation.resume(fix?.let { Coordinates(it.latitude, it.longitude) }) }
            }
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}
