package com.wherever.mobile.feature.business.data

import android.content.Context
import android.location.Address as AndroidAddress
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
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
    override suspend fun addressAt(point: GeoPoint): Address? = firstResult(
        legacy = { geocoder ->
            @Suppress("DEPRECATION") // La versión con listener es de Android 13; minSdk es 26.
            geocoder.getFromLocation(point.lat, point.lng, 1)
        },
        query = GeocodeQuery.At(point)
    )?.let {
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
        val name = addressQuery(address)
        return firstResult(
            legacy = { geocoder ->
                @Suppress("DEPRECATION") // La versión con listener es de Android 13; minSdk es 26.
                geocoder.getFromLocationName(name, 1)
            },
            query = GeocodeQuery.Named(name)
        )?.takeIf { it.hasLatitude() && it.hasLongitude() }?.let { GeoPoint(it.latitude, it.longitude) }
    }

    /**
     * Primer resultado del `Geocoder`. En Android 13+ con listener ([geocodeAsync]); antes, la llamada bloqueante
     * [legacy] en el dispatcher de E/S. Nada aquí nombra `Geocoder.GeocodeListener`: en Android 12 o anterior esa
     * clase no existe y una lambda que la nombre cierra la app (prueba en teléfono de nv-98).
     */
    private suspend fun firstResult(legacy: (Geocoder) -> List<AndroidAddress>?, query: GeocodeQuery): AndroidAddress? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, MEXICO)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocodeAsync(geocoder, query) { if (continuation.isActive) continuation.resume(it) }
            }
        } else {
            withContext(dispatchers.io) {
                try {
                    legacy(geocoder)?.firstOrNull()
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

/** Qué se busca: la dirección de un punto o el punto de una dirección. */
private sealed interface GeocodeQuery {
    data class At(val point: GeoPoint) : GeocodeQuery

    data class Named(val name: String) : GeocodeQuery
}

/** Solo Android 13+: aquí vive el único uso de `Geocoder.GeocodeListener`. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun geocodeAsync(geocoder: Geocoder, query: GeocodeQuery, deliver: (AndroidAddress?) -> Unit) {
    val listener = object : Geocoder.GeocodeListener {
        override fun onGeocode(addresses: MutableList<AndroidAddress>) = deliver(addresses.firstOrNull())

        override fun onError(errorMessage: String?) = deliver(null)
    }
    runCatching {
        when (query) {
            is GeocodeQuery.At -> geocoder.getFromLocation(query.point.lat, query.point.lng, 1, listener)
            is GeocodeQuery.Named -> geocoder.getFromLocationName(query.name, 1, listener)
        }
    }.onFailure { deliver(null) }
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
 * «Calle y número» juntos como los escribe el dueño; municipio solo de `subAdminArea`: sin él queda vacío y el dueño
 * lo escribe, porque `locality` suele ser una localidad (D-98e). Colonia de `subLocality` o, si falta, la localidad
 * cuando no es el municipio. C.P. solo si son 5 dígitos. Sin nada útil, `null`.
 */
internal fun addressFromParts(parts: AddressParts): Address? {
    val locality = parts.locality.orEmpty().trim()
    val city = parts.municipality.orEmpty().trim()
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
