package com.wherever.mobile.feature.auth.domain

import com.wherever.mobile.core.common.Result

data class Registration(
    val name: String,
    val birthDate: String,
    val email: String,
    val password: String,
    val acceptsTerms: Boolean
)

data class ActiveSession(
    val id: String,
    val model: String,
    val system: String,
    val lastUsed: String,
    val isCurrent: Boolean
)

/** A dónde ir después de abrir sesión. */
enum class PostAuthDestination { HOME, TASTES, DELETION_PENDING }

/** Lo que una cuenta nueva de Google debe completar antes de crearse (specs/nv-70): 18+ y términos. */
data class GoogleSignup(val birthDate: String, val acceptsTerms: Boolean)

/** Resultado de entrar con Google. */
sealed interface GoogleSignInResult {
    data class SignedIn(val destination: PostAuthDestination) : GoogleSignInResult

    /** 422 `registro_incompleto`: el correo no tiene cuenta y hacen falta fecha y términos. */
    data object NeedsSignup : GoogleSignInResult
}

/** ID de cliente OAuth web (`BuildConfig` por variante). Vacío = «Continuar con Google» no disponible. */
data class GoogleSignInConfig(val webClientId: String) {
    val isAvailable: Boolean get() = webClientId.isNotBlank()
}

@Suppress("TooManyFunctions") // Una función por endpoint de la API (docs/contexto_api_sprint1.md).
interface AuthRepository {
    suspend fun hasSession(): Boolean

    suspend fun login(email: String, password: String): Result<PostAuthDestination>

    /**
     * `POST /auth/google` con el `id_token` de Credential Manager (specs/nv-70). Sin [signup] entra o vincula una
     * cuenta existente; con [signup] crea la cuenta. El token no se guarda ni se registra.
     */
    suspend fun signInWithGoogle(idToken: String, signup: GoogleSignup? = null): Result<GoogleSignInResult>

    suspend fun isEmailAvailable(email: String): Result<Boolean>

    suspend fun register(registration: Registration): Result<Unit>

    suspend fun recoverPassword(email: String): Result<Unit>

    suspend fun resendVerification(): Result<Unit>

    /** NuevaContrasena (nv-58): `POST /auth/restablecer` con el código del correo; guarda la sesión que devuelve. */
    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<PostAuthDestination>

    /** 04_RevisaCorreo (nv-58): `POST /auth/verificar-correo` con el código; con sesión, refresca el perfil. */
    suspend fun verifyEmail(code: String): Result<Unit>

    suspend fun sessions(): Result<List<ActiveSession>>

    suspend fun closeSession(id: String): Result<Unit>

    /** Borra la sesión local aunque la llamada falle. */
    suspend fun logout()

    /** Solo borra la sesión local si el servidor confirmó. */
    suspend fun logoutAll(): Result<Unit>

    suspend fun clearLocalSession()

    suspend fun skipTastes()
}
