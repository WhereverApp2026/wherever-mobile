package com.wherever.mobile.feature.business.domain

/** Rol que el backend agrega con `POST /negocios` y que abre las rutas de comerciante. */
const val MERCHANT_ROLE = "comerciante"

/**
 * Roles de la sesión, leídos del access token (claim `roles`, specs/nv-71).
 * Solo decide si vale la pena pedir las rutas de comerciante; la API vuelve a revisar el rol en cada llamada.
 */
interface SessionRoles {
    suspend fun isMerchant(): Boolean
}
