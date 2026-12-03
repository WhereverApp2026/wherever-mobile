package com.wherever.mobile.feature.places.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** La API pide `q` de 2 a 200 caracteres. */
const val SEMANTIC_MAX_CHARS = 200

/** De dónde salen los resultados de `GET /lugares/semantica` (specs/nv-89). */
enum class SemanticSource {
    /** Embeddings: cada lugar trae `afinidad` de 0 a 1. */
    MEANING,

    /** IA apagada, sin cupo o caída: motor de reglas con las palabras del texto; llega con `aviso`. */
    RULES
}

/** Un lugar parecido a lo que se describió; [affinity] solo con [SemanticSource.MEANING]. */
data class SemanticPlace(val place: PlaceCard, val affinity: Double?)

data class SemanticResult(val source: SemanticSource, val notice: String?, val places: List<SemanticPlace>)

/** 120 «Buscar por significado» (specs/nv-89): lugares cercanos en significado a una frase libre. */
interface SemanticSearchRepository {
    suspend fun search(query: String): Result<SemanticResult>
}

private const val EARTH_RADIUS_M = 6_371_000.0

/** Distancia en línea recta (haversine): la tarjeta semántica no trae `distancia_m` (specs/nv-89). */
fun GeoPoint.metersTo(other: GeoPoint): Double {
    val dLat = Math.toRadians(other.lat - lat)
    val dLng = Math.toRadians(other.lng - lng)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(other.lat)) * sin(dLng / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(a))
}
