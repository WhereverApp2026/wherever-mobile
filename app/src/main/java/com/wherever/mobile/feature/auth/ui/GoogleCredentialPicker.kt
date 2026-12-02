package com.wherever.mobile.feature.auth.ui

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** «Sign in with Google» puede responder con el tipo general o con el suyo (googleid 1.2). */
private val GOOGLE_ID_TOKEN_TYPES = setOf(
    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL
)

/**
 * Abre «Sign in with Google» de Credential Manager (constitución E-09, specs/nv-70) con el ID de cliente **web**:
 * es la audiencia (`aud`) que valida `POST /auth/google`. [context] debe ser el de la Activity,
 * que muestra el selector.
 */
internal suspend fun pickGoogleIdToken(context: Context, serverClientId: String): GooglePickerResult {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId).build())
        .build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type in GOOGLE_ID_TOKEN_TYPES) {
            GooglePickerResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GooglePickerResult.Failed
        }
    } catch (_: GetCredentialCancellationException) {
        GooglePickerResult.Cancelled
    } catch (_: NoCredentialException) {
        GooglePickerResult.NoAccount
    } catch (_: GetCredentialException) {
        GooglePickerResult.Failed
    } catch (_: GoogleIdTokenParsingException) {
        GooglePickerResult.Failed
    }
}
