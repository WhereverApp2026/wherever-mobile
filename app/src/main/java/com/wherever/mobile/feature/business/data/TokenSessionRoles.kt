package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.network.ApiJson
import com.wherever.mobile.core.security.TokenStore
import com.wherever.mobile.feature.business.domain.MERCHANT_ROLE
import com.wherever.mobile.feature.business.domain.SessionRoles
import java.util.Base64
import javax.inject.Inject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Lee el rol del token guardado (cifrado en `core/security`); no guarda nada aparte (specs/nv-71 §5). */
class TokenSessionRoles @Inject constructor(private val tokens: TokenStore) : SessionRoles {
    override suspend fun isMerchant(): Boolean = MERCHANT_ROLE in rolesOf(tokens.current()?.accessToken)
}

/**
 * `roles` del payload del JWT (`header.payload.firma`, base64url sin relleno). No verifica la firma: eso lo hace
 * la API. Un token ilegible cuenta como sin roles, y entonces la app manda al alta como con un 403.
 */
internal fun rolesOf(accessToken: String?): List<String> {
    val payload = accessToken?.split('.')?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return emptyList()
    return runCatching {
        val json = String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)
        ApiJson.parseToJsonElement(json).jsonObject[ROLES_CLAIM]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            .orEmpty()
    }.getOrDefault(emptyList())
}

private const val ROLES_CLAIM = "roles"
