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
 * «Estoy en mi negocio» con el `Geocoder` del teléfono (specs/nv-96, D-96c). Sin librerías nuevas.
 * Las coordenadas van al servicio de geocodificación del sistema; no se guardan ni se registran.
 */
class GeocoderAddressLookup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) : AddressLookup {
    override suspend fun addressAt(point: GeoPoint): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, MEXICO)
        val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(
                    point.lat,
                    point.lng,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<AndroidAddress>) {
                            continuation.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            continuation.resume(null)
                        }
                    }
                )
            }
        } else {
            withContext(dispatchers.io) {
                try {
                    @Suppress("DEPRECATION") // La versión con listener es de Android 13; minSdk es 26.
                    geocoder.getFromLocation(point.lat, point.lng, 1)?.firstOrNull()
                } catch (_: IOException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }
        return found?.let {
            addressFromParts(
                AddressParts(
                    street = it.thoroughfare,
                    number = it.subThoroughfare,
                    neighborhood = it.subLocality,
                    city = it.locality ?: it.subAdminArea,
                    state = it.adminArea,
                    zip = it.postalCode
                )
            )
        }
    }

    private companion object {
        val MEXICO: Locale = Locale.forLanguageTag("es-MX")
    }
}

/** Lo que trae `android.location.Address`, sin depender de Android para probarlo. */
internal data class AddressParts(
    val street: String?,
    val number: String?,
    val neighborhood: String?,
    val city: String?,
    val state: String?,
    val zip: String?
)

/** «Calle y número» juntos como los escribe el dueño; C.P. solo si son 5 dígitos. Sin nada útil, `null`. */
internal fun addressFromParts(parts: AddressParts): Address? {
    val address = Address(
        street = joinStreetNumber(parts.street.orEmpty(), parts.number.orEmpty()),
        neighborhood = parts.neighborhood.orEmpty().trim(),
        city = parts.city.orEmpty().trim(),
        state = parts.state.orEmpty().trim(),
        zip = parts.zip.orEmpty().trim().takeIf { zip -> zip.length == ZIP_LENGTH && zip.all(Char::isDigit) }.orEmpty()
    )
    return address.takeIf { it != Address() }
}
