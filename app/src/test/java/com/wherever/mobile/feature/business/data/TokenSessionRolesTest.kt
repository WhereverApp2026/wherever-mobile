package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.testing.FakeTokenStore
import java.util.Base64
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** nv-71: el rol sale del claim `roles` del access token, como lo emite el backend (`middleware.Claims`). */
class TokenSessionRolesTest {
    private fun jwt(payload: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        return "$header.${encoder.encodeToString(payload.toByteArray())}.firma"
    }

    private fun session(access: String) = SessionTokens(access, "r", "2026-12-03T00:00:00Z")

    @Test
    fun `con comerciante en roles es comerciante`() = runTest {
        val store = FakeTokenStore(session(jwt("""{"sub":"u1","sid":"s1","roles":["consumidor","comerciante"]}""")))

        assertTrue(TokenSessionRoles(store).isMerchant())
    }

    @Test
    fun `un consumidor no es comerciante`() = runTest {
        val store = FakeTokenStore(session(jwt("""{"sub":"u1","sid":"s1","roles":["consumidor"]}""")))

        assertFalse(TokenSessionRoles(store).isMerchant())
    }

    @Test
    fun `sin sesion o con un token ilegible no hay roles`() = runTest {
        assertFalse(TokenSessionRoles(FakeTokenStore()).isMerchant())
        assertEquals(emptyList<String>(), rolesOf("no-es-un-jwt"))
        assertEquals(emptyList<String>(), rolesOf("a.%%%.c"))
        assertEquals(emptyList<String>(), rolesOf(jwt("""{"sub":"u1"}""")))
        assertEquals(emptyList<String>(), rolesOf(jwt("""{"roles":"comerciante"}""")))
    }
}
