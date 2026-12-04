package com.wherever.mobile.feature.business.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Límites del alta (specs/nv-34). */
const val NAME_MIN = 3
const val NAME_MAX = 60
const val DESCRIPTION_MAX = 300
const val MIN_PHOTOS = 3
const val MAX_PHOTOS = 10
const val CLABE_LENGTH = 18
const val DOCUMENT_MAX_BYTES = 5L * 1024 * 1024
const val PRICE_LEVELS = 3

/** Días de la semana como los numera la API (0 = domingo). */
const val DAYS_IN_WEEK = 7

data class Catalog(val categories: List<Option>, val services: List<Option>)

data class Option(val id: String, val name: String)

/**
 * Dirección del alta. En 44_NegUbic `street` es «Calle y número» en un solo campo (Figma); `number` solo llega al
 * leer de la API y se junta con la calle (specs/nv-96, D-96a).
 */
data class Address(
    val street: String = "",
    val number: String = "",
    val neighborhood: String = "",
    val city: String = "",
    val state: String = "",
    val zip: String = ""
) {
    /** Todo lo que pide `validateAddress` del backend: calle con número, colonia, municipio, estado y C.P. */
    val complete: Boolean
        get() = splitStreetNumber(street) != null &&
            neighborhood.isNotBlank() &&
            city.isNotBlank() &&
            state.isNotBlank() &&
            zip.length == ZIP_LENGTH &&
            zip.all(Char::isDigit)

    /** «Calle y número» escrito pero sin número reconocible: la pantalla explica cómo escribirlo. */
    val missingNumber: Boolean get() = street.isNotBlank() && splitStreetNumber(street) == null
}

const val ZIP_LENGTH = 5

private val WITHOUT_NUMBER = setOf("s/n", "sn")

private val STREET_NUMBER = Regex(
    """^(.*?\S)[\s,]+(?:#|no\.?|n[úu]m\.?|n[º°])?\s*(\d+\s*[a-z]?(?:\s*[-/]\s*[a-z0-9]+)?|s\s*/?\s*n)$""",
    RegexOption.IGNORE_CASE
)

/**
 * Separa «Calle y número» (D-96a): el número es el último bloque con dígitos, con o sin «#», «No.» o «Núm.»,
 * o «S/N». «Rio Guadalquivir #39» → («Rio Guadalquivir», «39»). Sin número, `null`.
 */
fun splitStreetNumber(text: String): Pair<String, String>? {
    val match = STREET_NUMBER.matchEntire(text.trim()) ?: return null
    val street = match.groupValues[1].trim().trimEnd(',', '#').trim()
    val raw = match.groupValues[2].trim()
    val number = if (raw.filterNot(Char::isWhitespace).lowercase() in WITHOUT_NUMBER) "S/N" else raw
    return if (street.isEmpty()) null else street to number
}

/** Dirección de un punto y punto de una dirección para «Estoy en mi negocio» (specs/nv-96 D-96c, nv-98 D-98g). */
interface AddressLookup {
    /** `null` si el teléfono no tiene el servicio o no hay resultado. */
    suspend fun addressAt(point: GeoPoint): Address?

    /** Punto de la dirección escrita; `null` sin servicio o sin resultado. */
    suspend fun pointOf(address: Address): GeoPoint? = null
}

/** Cada toque reemplaza la dirección; lo que el `Geocoder` no trae se conserva (specs/nv-98, D-98f). */
fun Address.replaceWith(found: Address): Address = copy(
    street = found.street.ifBlank { street },
    number = if (found.street.isBlank()) number else "",
    neighborhood = found.neighborhood.ifBlank { neighborhood },
    city = found.city.ifBlank { city },
    state = found.state.ifBlank { state },
    zip = found.zip.ifBlank { zip }
)

/** Con calle y municipio escritos ya se puede buscar su punto (D-98g). */
val Address.searchable: Boolean get() = street.isNotBlank() && city.isNotBlank()

/** La ubicación tomada queda lejos de la dirección escrita: más de 1 km (D-98g). */
const val FAR_FROM_ADDRESS_METERS = 1_000.0

private const val EARTH_RADIUS_METERS = 6_371_000.0

/** Distancia en metros sobre la esfera (haversine). */
fun GeoPoint.metersTo(other: GeoPoint): Double {
    val dLat = Math.toRadians(other.lat - lat)
    val dLng = Math.toRadians(other.lng - lng)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(other.lat)) * sin(dLng / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
}

/** Calle y número de la API en un solo texto para el campo de 44_NegUbic. */
fun joinStreetNumber(street: String, number: String): String =
    listOf(street.trim(), number.trim()).filter { it.isNotEmpty() }.joinToString(" ")

/** Horario de un día: abierto de `opens` a `closes` (HH:MM) o cerrado. */
data class DaySchedule(val day: Int, val opens: String = "", val closes: String = "", val closed: Boolean = true)

/** Estados de `GET /negocios/mios` (`internal/negocios/model.go` del backend; specs/nv-59). */
enum class BusinessState(val apiKey: String) {
    DRAFT("borrador"),
    IN_REVIEW("en_revision"),
    REJECTED("rechazado"),
    APPROVED("aprobado"),
    PAUSED("pausado"),

    /** Estado que la app aún no conoce: nunca se toma como borrador, o el alta daría 409 `alta_cerrada`. */
    UNKNOWN("");

    /** La API solo deja guardar pasos del alta en borrador o rechazado (`editables` del backend). */
    val editable: Boolean get() = this == DRAFT || this == REJECTED

    companion object {
        fun fromApi(key: String): BusinessState = entries.firstOrNull { it != UNKNOWN && it.apiKey == key } ?: UNKNOWN
    }
}

enum class PhotoType(val apiKey: String) { FACADE("fachada"), INTERIOR("interior"), PRODUCT("producto") }

enum class DocumentType(val apiKey: String) {
    INE_FRONT("ine_frente"),
    INE_BACK("ine_reverso"),
    PROOF_OF_ADDRESS("comprobante_domicilio")
}

data class BusinessPhoto(val id: String, val url: String)

/** Negocio en alta (`POST /negocios`, `GET /negocios/mios`, `PATCH alta/{paso}`). */
data class BusinessDraft(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val state: BusinessState,
    val step: Int,
    val version: Long,
    val photos: List<BusinessPhoto> = emptyList(),
    val address: Address = Address(),
    val schedules: List<DaySchedule> = emptyList(),
    val priceLevel: Int = 0,
    val averagePrice: Int = 0,
    val services: List<String> = emptyList(),
    val hasIne: Boolean = false,
    val hasProofOfAddress: Boolean = false,
    /** `POST /negocios` agregó el rol comerciante: el token actual aún no lo trae. */
    val requiresRefresh: Boolean = false
)

/** Alta del negocio (specs/nv-34). Cada paso guarda en la API con `If-Match`; la app no guarda el expediente. */
interface BusinessOnboardingRepository {
    suspend fun catalog(): Result<Catalog>

    /** Altas de quien llama, de la más nueva a la más vieja. Sin rol comerciante = lista vacía. */
    suspend fun mine(): Result<List<BusinessDraft>>

    suspend fun create(name: String, category: String, description: String): Result<BusinessDraft>

    /**
     * Renueva la sesión para que el token traiga el rol `comerciante` que `POST /negocios` acaba de agregar
     * (`requiere_refresh`, specs/nv-100). Sin ella, los pasos del alta responden 403.
     */
    suspend fun activateMerchant(): Result<Unit>

    /** Paso 2: dirección y ubicación (dentro de México). */
    suspend fun saveLocation(draft: BusinessDraft, address: Address, point: GeoPoint): Result<BusinessDraft>

    /** Paso 3: horarios. */
    suspend fun saveSchedules(draft: BusinessDraft, schedules: List<DaySchedule>): Result<BusinessDraft>

    /** Paso 5: precios y servicios. */
    suspend fun saveOperation(
        draft: BusinessDraft,
        priceLevel: Int,
        averagePrice: Int,
        services: List<String>
    ): Result<BusinessDraft>

    /** Registra una foto ya subida por `PhotoRepository` (`POST /negocios/{id}/fotos`). */
    suspend fun addPhoto(draft: BusinessDraft, imageId: String, type: PhotoType): Result<BusinessDraft>

    /** Paso 4: confirma que hay al menos 3 fotos. */
    suspend fun confirmPhotos(draft: BusinessDraft): Result<BusinessDraft>

    /** Consentimiento expreso `datos_negocio` con las versiones vigentes; sin él, documentos y CLABE dan 422. */
    suspend fun acceptBusinessDataConsent(): Result<Unit>

    /** Multipart directo a la API (`tipo` y `archivo`), JPEG, PNG o PDF de hasta 5 MB. */
    suspend fun uploadDocument(draft: BusinessDraft, type: DocumentType, source: String): Result<Unit>

    /** Paso 6: INE y comprobante vigentes. */
    suspend fun confirmDocuments(draft: BusinessDraft): Result<BusinessDraft>

    /** CLABE opcional (no frena el envío). */
    suspend fun saveDepositAccount(draft: BusinessDraft, clabe: String, holder: String): Result<Unit>

    /** `POST /negocios/{id}/publicar`: el negocio queda `aprobado` y visible; 422 trae lo que falta en `campos`. */
    suspend fun publish(draft: BusinessDraft): Result<BusinessDraft>

    /** «Que la IA me ayude»: descripción a partir de 3 palabras. No se guarda. */
    suspend fun suggestDescription(draft: BusinessDraft, words: List<String>): Result<String>
}

private const val DECIMAL = 10

/** Pesos del dígito verificador de la CLABE (Banxico): 3, 7, 1 repetidos. */
private val CLABE_WEIGHTS = listOf(CLABE_WEIGHT_1, CLABE_WEIGHT_2, CLABE_WEIGHT_3)
private const val CLABE_WEIGHT_1 = 3
private const val CLABE_WEIGHT_2 = 7
private const val CLABE_WEIGHT_3 = 1

/** CLABE: 18 dígitos y dígito verificador (pesos 3, 7, 1), como la valida la API. */
fun isValidClabe(clabe: String): Boolean {
    if (clabe.length != CLABE_LENGTH || !clabe.all(Char::isDigit)) return false
    val sum = clabe.take(CLABE_LENGTH - 1).mapIndexed { index, c ->
        c.digitToInt() * CLABE_WEIGHTS[index % CLABE_WEIGHTS.size] % DECIMAL
    }.sum()
    return (DECIMAL - sum % DECIMAL) % DECIMAL == clabe.last().digitToInt()
}

fun isValidBusinessName(name: String): Boolean = name.trim().length in NAME_MIN..NAME_MAX

/** HH:MM de 00:00 a 23:59. */
fun isValidTime(value: String): Boolean = Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)

/** Abre antes de cerrar, ambos en HH:MM. */
fun DaySchedule.isValidRange(): Boolean = isValidTime(opens) && isValidTime(closes) && opens < closes
