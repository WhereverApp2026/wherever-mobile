package com.wherever.mobile.feature.auth.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.UiText
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Boceto 2 (03_Login y 05_Registro): «Continuar con Google» abre el selector y, con cuenta nueva,
 * la hoja de registro (nv-70).
 */
@RunWith(AndroidJUnit4::class)
class GoogleSignInBlockTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun tocarGoogleLlamaAlViewModelSinAvisoDeLlegaPronto() {
        var clicks = 0
        compose.setContent {
            WhereverTheme { GoogleSignInContent(GoogleSignInUiState(available = true), "login_google", { clicks++ }) }
        }

        compose.onNodeWithTag("login_google").assertIsDisplayed().assertIsEnabled().performClick()

        assertEquals(1, clicks)
        compose.onNodeWithTag("login_google_soon").assertDoesNotExist()
        compose.onNodeWithTag("login_google_error").assertDoesNotExist()
    }

    @Test
    fun mientrasEnviaElBotonSeDeshabilitaYElErrorSeMuestra() {
        val state = GoogleSignInUiState(
            available = true,
            submitting = true,
            error = UiText.Res(R.string.auth_google_error_linked)
        )
        compose.setContent { WhereverTheme { GoogleSignInContent(state, "register_google", {}) } }

        compose.onNodeWithTag("register_google").assertIsNotEnabled()
        compose.onNodeWithTag("register_google_error").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.auth_google_error_linked)).assertIsDisplayed()
    }

    @Test
    fun cuentaNuevaPideFechaYTerminosAntesDeCrear() {
        var terms = 0
        compose.setContent {
            WhereverTheme {
                GoogleSignupSheet(
                    form = GoogleSignupForm(birthDate = LocalDate.parse("1999-04-12")),
                    today = LocalDate.parse("2026-12-02"),
                    onBirthDateChange = {},
                    onTermsChange = { terms++ },
                    onSubmit = {},
                    onDismiss = {},
                    onHelp = {}
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.auth_google_signup_title)).assertIsDisplayed()
        compose.onNodeWithTag("google_signup_birth_date").assertIsDisplayed()
        compose.onNodeWithTag("google_signup_submit").assertIsNotEnabled()
        compose.onNodeWithTag("google_signup_terms").performClick()
        assertEquals(1, terms)
    }

    @Test
    fun conFechaYTerminosSePuedeCrearLaCuenta() {
        var submits = 0
        compose.setContent {
            WhereverTheme {
                GoogleSignupSheet(
                    form = GoogleSignupForm(birthDate = LocalDate.parse("1999-04-12"), acceptsTerms = true),
                    today = LocalDate.parse("2026-12-02"),
                    onBirthDateChange = {},
                    onTermsChange = {},
                    onSubmit = { submits++ },
                    onDismiss = {},
                    onHelp = {}
                )
            }
        }

        compose.onNodeWithTag("google_signup_submit").assertIsEnabled().performClick()
        assertEquals(1, submits)
    }
}
