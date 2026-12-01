package com.wherever.mobile.feature.business.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.business.domain.isValidTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** specs/nv-60: la hora se escribe con solo dígitos y queda en `HH:MM`. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TimeFieldTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `los digitos se vuelven HH MM`() {
        assertEquals("", timeFromDigits(""))
        assertEquals("1", timeFromDigits("1"))
        assertEquals("18", timeFromDigits("18"))
        assertEquals("18:0", timeFromDigits("180"))
        assertEquals("18:00", timeFromDigits("1800"))
        assertEquals("18:00", timeFromDigits("18001"))
        assertEquals("18:00", timeFromDigits("18:00"))
        assertEquals("09:30", timeFromDigits("0930"))
        assertTrue(isValidTime(timeFromDigits("0930")))
        assertFalse(isValidTime(timeFromDigits("930")))
        assertFalse(isValidTime(timeFromDigits("2460")))
    }

    @Test
    fun `escribir 1800 con el teclado numerico deja 18 00 y se puede borrar`() {
        var saved = ""
        compose.setContent {
            WhereverTheme {
                var value by remember { mutableStateOf("") }
                TimeField(
                    label = "Desde",
                    value = value,
                    onValueChange = {
                        value = it
                        saved = it
                    },
                    tag = "time"
                )
            }
        }

        compose.onNodeWithTag("time").performTextInput("1800")
        compose.waitForIdle()
        assertEquals("18:00", saved)
        compose.onNodeWithTag("time").assert(hasText("18:00"))

        compose.onNodeWithTag("time").performTextClearance()
        compose.onNodeWithTag("time").performTextInput("0930")
        compose.waitForIdle()
        assertEquals("09:30", saved)
    }
}
