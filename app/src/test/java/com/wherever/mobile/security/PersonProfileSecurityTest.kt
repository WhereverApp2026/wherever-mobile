package com.wherever.mobile.security

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test

/** nv-77 §5: el contenido de otra persona no se guarda ni se registra, y la app no lee datos de contacto. */
class PersonProfileSecurityTest {
    private val sources = listOf(
        "src/main/java/com/wherever/mobile/feature/friends/data/PersonProfileApi.kt",
        "src/main/java/com/wherever/mobile/feature/friends/ui/PersonTabsViewModel.kt",
        "src/main/java/com/wherever/mobile/feature/friends/ui/PersonTabs.kt"
    )

    @Test
    fun `las pestanas no tocan Room, disco ni logs`() {
        sources.forEach { path ->
            val source = File(path).readText()
            listOf("Dao", "RoomDatabase", "SharedPreferences", "DataStore", "Log.", "println", "Timber").forEach {
                assertFalse("$path usa $it", source.contains(it))
            }
        }
    }

    @Test
    fun `el perfil ajeno no lee correo, telefono, codigo de amigo ni ubicacion`() {
        val dtos = File("src/main/java/com/wherever/mobile/feature/friends/data/FriendsApi.kt").readText()
            .substringAfter("data class PersonDetailDto").substringBefore("@Serializable")
        val tabs = File(sources.first()).readText()
        listOf("\"correo\"", "\"telefono\"", "\"codigo_amigo\"", "\"ubicacion\"").forEach {
            assertFalse("PersonDetailDto lee $it", dtos.contains(it))
            assertFalse("PersonProfileApi lee $it", tabs.contains(it))
        }
    }
}
