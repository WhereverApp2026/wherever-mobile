package com.wherever.mobile.core.network

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.DispatcherProvider
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.core.security.TokenStore
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_UNPROCESSABLE = 422

/**
 * Renovación del token con un solo candado para el `Authenticator` y para quien la pida (specs/nv-100, D-100a).
 *
 * La API rota el refresh y reusar uno viejo cierra todas las sesiones, así que el lock es obligatorio:
 * quien espera compara su token con el actual y reutiliza el nuevo. Ver specs/nv-04 §3.2.
 */
class SessionRefresher(
    private val tokenStore: TokenStore,
    private val refreshApi: RefreshApi,
    private val sessionEvents: SessionEvents
) {
    private val lock = Any()

    /** Ante un 401: renueva si [sent] sigue siendo el token actual; si otro hilo ya renovó, usa el nuevo. */
    @Throws(IOException::class)
    fun freshAccessToken(sent: String): String? = synchronized(lock) {
        val current = runBlocking { tokenStore.current() } ?: return null
        if (current.accessToken != sent) current.accessToken else refresh(current)
    }

    /**
     * Renueva aunque el token siga vigente: el backend cambió los roles (`requiere_refresh`, specs/nv-100).
     * Devuelve false sin sesión, con la sesión rechazada (ya limpia y avisada) o ante un fallo transitorio.
     */
    @Throws(IOException::class)
    fun refreshNow(): Boolean = synchronized(lock) {
        val current = runBlocking { tokenStore.current() } ?: return false
        refresh(current) != null
    }

    /**
     * Una falla de red al renovar se propaga como [IOException]: la llamada termina en "Sin conexión" y la sesión
     * se conserva para reintentar. Antes devolvía null y el 401 original salía como "Credenciales inválidas"
     * (bug visto en el teléfono, specs/nv-55).
     */
    @Throws(IOException::class)
    private fun refresh(current: SessionTokens): String? {
        val result = refreshApi.refresh(RefreshRequestDto(current.refreshToken)).execute()
        val body = result.body()
        return when {
            result.isSuccessful && body != null -> {
                val rotated = SessionTokens(body.accessToken, body.refreshToken, body.expiresAt)
                runBlocking { tokenStore.save(rotated) }
                rotated.accessToken
            }
            result.code() == HTTP_UNAUTHORIZED || result.code() == HTTP_UNPROCESSABLE -> {
                runBlocking { tokenStore.clear() }
                sessionEvents.notifySessionExpired()
                null
            }
            // 429, 503 o similar: fallo transitorio, se conserva la sesión (duda D16).
            else -> null
        }
    }
}

/** Renovar la sesión desde la lógica de una funcionalidad, fuera del `Authenticator` (specs/nv-100). */
interface SessionRenewer {
    /** `Network` sin red; `Server` si la API no renovó (la sesión rechazada ya se cerró y se avisó). */
    suspend fun renew(): Result<Unit>
}

class TokenSessionRenewer(private val refresher: SessionRefresher, private val dispatchers: DispatcherProvider) :
    SessionRenewer {
    override suspend fun renew(): Result<Unit> = withContext(dispatchers.io) {
        try {
            if (refresher.refreshNow()) Result.Success(Unit) else Result.Failure(AppError.Server())
        } catch (_: IOException) {
            Result.Failure(AppError.Network)
        }
    }
}
