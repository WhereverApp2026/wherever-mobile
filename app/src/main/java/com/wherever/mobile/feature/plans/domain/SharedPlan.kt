package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.domain.PlaceCard
import java.net.URI
import java.net.URISyntaxException

/** El código de un enlace: base64url de 128 bits (22 caracteres); se acepta un margen por si cambia. */
private val SHARE_CODE = Regex("^[A-Za-z0-9_-]{16,64}$")
private const val APP_SCHEME = "wherever"
private const val PLAN_PATH = "plan"
private const val CODE_KEY = "codigo="

/**
 * Vista pública de un plan compartido (`POST /planes/compartidos`, specs/nv-75). La API no manda personas,
 * notas ni presupuesto; [capacity] en 0 = sin dato de cupo.
 */
data class SharedPlan(
    val name: String,
    val date: String,
    val people: Int,
    val mobility: Mobility,
    val costPerPerson: Int,
    val stops: List<SharedStop>,
    val capacity: Int,
    val taken: Int,
    val expiresAt: String
) {
    val full: Boolean get() = capacity > 0 && taken >= capacity
}

/** Parada de la vista pública: el lugar puede faltar si el negocio ya no está visible. */
data class SharedStop(val place: PlaceCard?, val arrives: String, val minutes: Int)

/** Abrir y usar un enlace de plan (specs/nv-75). El código va siempre en el cuerpo, nunca en la ruta. */
interface SharedPlansRepository {
    /** 404 = enlace inexistente, revocado, vencido o de un plan borrado (la API no distingue). */
    suspend fun open(code: String): Result<SharedPlan>

    /** Entra confirmado al grupo y devuelve su id. 404 revocado, 410 vencido, 409 sin cupo. */
    suspend fun join(code: String): Result<String>
}

/**
 * El código de un enlace de Wherever o null si el enlace no es de un plan nuestro:
 * - `https://{appLinkHost}/plan#codigo=…` (el que da `POST /planes/{id}/compartir`);
 * - `wherever://plan/{codigo}` o `wherever://plan#codigo=…`.
 * Otro esquema, otro host o un código con caracteres raros = null (specs/nv-75 §5).
 */
fun sharedPlanCode(link: String?, appLinkHost: String): String? {
    if (link.isNullOrBlank()) return null
    val uri = try {
        URI(link.trim())
    } catch (_: URISyntaxException) {
        return null
    }
    val scheme = uri.scheme?.lowercase()
    val host = uri.host?.lowercase()
    val path = uri.path.orEmpty().trim('/')
    val code = when {
        scheme == "https" && host != null && host == appLinkHost.lowercase() && path == PLAN_PATH -> fragmentCode(uri)
        scheme == APP_SCHEME && host == PLAN_PATH -> path.ifEmpty { null } ?: fragmentCode(uri)
        else -> null
    }
    return code?.takeIf { SHARE_CODE.matches(it) }
}

private fun fragmentCode(uri: URI): String? =
    uri.rawFragment?.takeIf { it.startsWith(CODE_KEY) }?.removePrefix(CODE_KEY)
