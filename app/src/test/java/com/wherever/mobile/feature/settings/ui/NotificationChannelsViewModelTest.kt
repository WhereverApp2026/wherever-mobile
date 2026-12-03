package com.wherever.mobile.feature.settings.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.profile.domain.PreferencesPatch
import com.wherever.mobile.feature.profile.domain.PrivacyPatch
import com.wherever.mobile.feature.profile.domain.ProfileExtras
import com.wherever.mobile.testing.FakeProfileRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-90 (Unit): 121 «Avisos por canal y teléfono». */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationChannelsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeProfileRepository(sampleProfile()).apply {
        extras.value = ProfileExtras(null, null, null, null, null, planReminders = false, emailPromotions = true)
    }

    @Test
    fun `muestra lo que la cuenta tiene encendido`() = runTest {
        val vm = NotificationChannelsViewModel(repository)
        advanceUntilIdle()
        val channels = vm.state.value.channels
        assertNotNull(channels)
        assertTrue(channels!!.plansAndFriends)
        assertFalse(channels.reminders)
        assertTrue(channels.emailPromotions)
    }

    @Test
    fun `cada interruptor manda solo su parte`() = runTest {
        val vm = NotificationChannelsViewModel(repository)
        advanceUntilIdle()
        vm.setPlansAndFriends(false)
        advanceUntilIdle()
        vm.setReminders(true)
        advanceUntilIdle()
        vm.setEmailPromotions(false)
        advanceUntilIdle()

        assertEquals(
            listOf(PreferencesPatch(social = false, groups = false), PreferencesPatch(planReminders = true)),
            repository.preferencePatches
        )
        assertEquals(listOf(PrivacyPatch(emailPromotions = false)), repository.privacyPatches)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun `quitar el telefono pide confirmacion y apaga que me encuentren por el`() = runTest {
        val vm = NotificationChannelsViewModel(repository)
        advanceUntilIdle()
        vm.askRemovePhone()
        assertTrue(vm.state.value.confirmRemovePhone)
        assertTrue(repository.privacyPatches.isEmpty())
        vm.removePhone()
        advanceUntilIdle()
        assertFalse(vm.state.value.confirmRemovePhone)
        assertEquals(listOf(PrivacyPatch(searchableByPhone = false)), repository.privacyPatches)
    }

    @Test
    fun `un error al guardar se muestra y sin red ni datos queda reintentar`() = runTest {
        repository.preferencesResult = Result.Failure(AppError.Network)
        val vm = NotificationChannelsViewModel(repository)
        advanceUntilIdle()
        vm.setReminders(true)
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)

        val empty = FakeProfileRepository().apply { refreshResult = Result.Failure(AppError.Network) }
        val offline = NotificationChannelsViewModel(empty)
        advanceUntilIdle()
        assertNull(offline.state.value.channels)
        assertNotNull(offline.state.value.loadError)
    }
}
