package com.wherever.mobile.feature.business.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.checkin.domain.checkinCodeFromQr
import com.wherever.mobile.feature.checkin.domain.isValidCheckinCode
import com.wherever.mobile.testing.FakeBusinessProfileRepository
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** specs/nv-64: el negocio ve su QR del mostrador y el viajero lo lee como código de check-in. */
@OptIn(ExperimentalCoroutinesApi::class)
class CounterQrViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBusinessProfileRepository()

    @Test
    fun `muestra el QR del negocio y reintenta tras un error`() = runTest {
        repository.qrResult = Result.Failure(AppError.Network)
        val vm = CounterQrViewModel(repository)
        vm.start("n1")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertNull(vm.state.value.content)

        repository.qrResult = Result.Success("wherever://checkin/QR7K2M")
        vm.load()
        advanceUntilIdle()

        assertEquals("wherever://checkin/QR7K2M", vm.state.value.content)
        assertNull(vm.state.value.error)
        assertEquals(listOf("qr n1", "qr n1"), repository.calls)
    }

    @Test
    fun `el contenido del QR da el codigo que espera la API`() {
        assertEquals("QR7K2M", checkinCodeFromQr("wherever://checkin/QR7K2M"))
        assertEquals("QR7K2M", checkinCodeFromQr("  WHEREVER://checkin/QR7K2M "))
        assertEquals("WH-ABC123", checkinCodeFromQr("WH-ABC123"))
        assertTrue(isValidCheckinCode(checkinCodeFromQr("wherever://checkin/QR7K2M")))
    }
}
