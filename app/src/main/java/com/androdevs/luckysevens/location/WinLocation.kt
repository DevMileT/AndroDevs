package com.androdevs.luckysevens.location

/**
 *Project: LuckynSeven
 *Created by: Milena
 *On: 29/11/2026 at 22:0
 *Year: 2026
 */

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Ubicación aproximada del jugador en el momento de una victoria (RF-24, D-14).
 * Solo se usa el permiso ACCESS_COARSE_LOCATION: el sistema entrega una posición
 * "borrosa". No se guarda ni se envía a ningún sitio salvo a SQLite, y no se escribe en el log.
 */
object WinLocation {

    // Tiempo máximo de espera. Si se supera, no hay ubicación y el juego sigue igual.
    private const val TIMEOUT_MS = 10_000L

    /** True si el jugador ya concedió la ubicación aproximada. */
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Pide UNA ubicación al sistema y espera como máximo TIMEOUT_MS. Devuelve null si no hay
     * permiso, si la ubicación está desactivada o si no llegó a tiempo. No bloquea el hilo
     * principal: espera suspendida, como una pausa que no congela la pantalla.
     */
    @SuppressLint("MissingPermission") // el permiso se comprueba en la primera línea
    suspend fun getApproximate(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = ContextCompat.getSystemService(context, LocationManager::class.java)
            ?: return null
        // Red primero (rápida y de bajo consumo); si no está activa, GPS; si no, no hay nada.
        val provider = when {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER
            else -> return null
        }
        return withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val signal = CancellationSignal()
                // Si se acaba el tiempo (o se cancela la corrutina), se avisa al sistema.
                continuation.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { location ->
                    // El sistema avisa una sola vez, con la ubicación o con null.
                    continuation.resume(location)
                }
            }
        }
    }
}