package com.wherever.mobile.security

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test

/** nv-80 §5: el teléfono es dato personal; no se guarda en el teléfono ni se registra. */
class PhoneSecurityTest {
    private val sources = listOf(
        "src/main/java/com/wherever/mobile/feature/account/domain/DialCode.kt",
        "src/main/java/com/wherever/mobile/feature/profile/ui/PhoneViewModel.kt",
        "src/main/java/com/wherever/mobile/feature/profile/ui/PhoneField.kt"
    )

    @Test
    fun `el numero no toca Room, disco ni logs`() {
        sources.forEach { path ->
            val source = File(path).readText()
            listOf("Dao", "RoomDatabase", "SharedPreferences", "DataStore", "Log.", "println", "Timber").forEach {
                assertFalse("$path usa $it", source.contains(it))
            }
        }
    }

    @Test
    fun `la respuesta solo trae si hay telefono, nunca el numero`() {
        val dto = File("src/main/java/com/wherever/mobile/feature/account/data/AccountApi.kt").readText()
            .substringAfter("data class PhoneStatusDto").substringBefore("\n")
        assertFalse("PhoneStatusDto lee el número", dto.contains("\"telefono\""))
    }
}
