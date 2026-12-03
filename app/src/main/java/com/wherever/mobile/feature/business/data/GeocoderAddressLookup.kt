package com.wherever.mobile.feature.business.data

import android.content.Context
import android.location.Address as AndroidAddress
import android.location.Geocoder
import android.os.Build
import com.wherever.mobile.core.common.DispatcherProvider
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.business.domain.Address
import com.wherever.mobile.feature.business.domain.AddressLookup
import com.wherever.mobile.feature.business.domain.ZIP_LENGTH
import com.wherever.mobile.feature.business.domain.joinStreetNumber
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * «Estoy en mi negocio» con el `Geocoder` del teléfono (specs/nv-96 D-96c, nv-98 D-98e y D-98g). Sin librerías
 * nuevas. Las coordenadas y la dirección van al servicio de geocodificación del sistema; no se guardan ni se registran.
 */
class GeocoderAddressLookup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) : AddressLookup {
    override suspend fun addressAt(point: GeoPoint): Address? = firstResult { geocoder, listener ->
        if (listener == null) {
            @Suppress("DEPRECATION") // La versión con listener es de Android 13; minSdk es 26.
            geocoder.getFromLocation(point.lat, point.lng, 1)
        } else {
            geocoder.getFromLocation(point.lat, point.lng, 1, listener)
            null
        }
    }?.let {
        addressFromParts(
            AddressParts(
                street = it.thoroughfare,
                number = it.subThoroughfare,
                neighborhood = it.subLocality,
                locality = it.locality,
                municipality = it.subAdminArea,
                state = it.adminArea,
                zip = it.postalCode
            )
        )
    }

    override suspend fun pointOf(address: Address): GeoPoint? {
        val query = addressQuery(address)
        return firstResult { geocoder, listener ->
            if (listener == null) {
                @Suppress("DEPRECATION") // La versión con listener es de Android 13; minSdk es 26.
                geocoder.getFromLocationName(query, 1)
            } else {
                geocoder.getFromLocationName(query, 1, listener)
                null
            }
        }?.takeIf { it.hasLatitude() && it.hasLongitude() }?.let { GeoPoint(it.latitude, it.longitude) }
    }

    /**
     * Primer resultado del `Geocoder`. En Android 13+ [request] recibe un listener y responde por él; antes recibe
     * `null` y devuelve la lista (llamada bloqueante, en el dispatcher de E/S).
     */
    private suspend fun firstResult(
        request: (Geocoder, Geocoder.GeocodeListener?) -> List<AndroidAddress>?
    ): AndroidAddress? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, MEXICO)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<AndroidAddress>) {
                        if (continuation.isActive) continuation.resume(addresses.firstOrNull())
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
                runCatching {
                    request(geocoder, listener)
                }.onFailure { if (continuation.isActive) continuation.resume(null) }
            }
        } else {
            withContext(dispatchers.io) {
                try {
                    request(geocoder, null)?.firstOrNull()
                } catch (_: IOException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }
    }

    private companion object {
        val MEXICO: Locale = Locale.forLanguageTag("es-MX")
    }
}

/**
 * Lo que trae `android.location.Address`, sin depender de Android para probarlo. En México `locality` es el pueblo
 * o la localidad y `subAdminArea` el municipio (D-98e).
 */
internal data class AddressParts(
    val street: String?,
    val number: String?,
    val neighborhood: String?,
    val locality: String?,
    val municipality: String?,
    val state: String?,
    val zip: String?
)

/**
 * «Calle y número» juntos como los escribe el dueño; municipio de `subAdminArea` (o `locality`); colonia de
 * `subLocality` o, si falta, la localidad cuando no es el municipio. C.P. solo si son 5 dígitos. Sin nada útil, `null`.
 */
internal fun addressFromParts(parts: AddressParts): Address? {
    val locality = parts.locality.orEmpty().trim()
    val city = parts.municipality.orEmpty().trim().ifEmpty { locality }
    val address = Address(
        street = joinStreetNumber(parts.street.orEmpty(), parts.number.orEmpty()),
        neighborhood = parts.neighborhood.orEmpty().trim().ifEmpty { locality.takeIf { it != city }.orEmpty() },
        city = city,
        state = parts.state.orEmpty().trim(),
        zip = parts.zip.orEmpty().trim().takeIf { zip -> zip.length == ZIP_LENGTH && zip.all(Char::isDigit) }.orEmpty()
    )
    return address.takeIf { it != Address() }
}

/** Texto para buscar el punto de la dirección escrita (D-98g). */
internal fun addressQuery(address: Address): String =
    listOf(address.street, address.neighborhood, address.city, address.state, address.zip, "México")
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(", ")
