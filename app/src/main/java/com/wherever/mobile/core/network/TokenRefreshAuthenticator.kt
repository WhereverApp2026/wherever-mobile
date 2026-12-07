package com.wherever.mobile.core.network

import com.wherever.mobile.core.security.TokenStore
import java.io.IOException
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Ante un 401 renueva una sola vez y repite la petición.
 *
 * El candado y la renovación viven en [SessionRefresher], compartido con el alta del negocio (specs/nv-100, D-100a):
 * la API rota el refresh y reusar uno viejo cierra todas las sesiones. Ver specs/nv-04 §3.2.
 */
class TokenRefreshAuthenticator(private val refresher: SessionRefresher) : Authenticator {
    constructor(tokenStore: TokenStore, refreshApi: RefreshApi, sessionEvents: SessionEvents) :
        this(SessionRefresher(tokenStore, refreshApi, sessionEvents))

    @Throws(IOException::class)
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null
        val sent = response.request.header(HEADER_AUTHORIZATION)?.removePrefix(BEARER_PREFIX)
        val fresh = sent?.let { refresher.freshAccessToken(it) }
        return fresh?.let {
            response.request.newBuilder().header(HEADER_AUTHORIZATION, BEARER_PREFIX + it).build()
        }
    }
}
