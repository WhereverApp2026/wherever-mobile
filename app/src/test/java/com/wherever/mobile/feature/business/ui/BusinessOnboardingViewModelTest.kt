package com.wherever.mobile.feature.business.ui

import app.cash.turbine.test
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.business.domain.Address
import com.wherever.mobile.feature.business.domain.AddressLookup
import com.wherever.mobile.feature.business.domain.BusinessState
import com.wherever.mobile.feature.business.domain.DESCRIPTION_MAX
import com.wherever.mobile.feature.business.domain.DocumentType
import com.wherever.mobile.feature.business.domain.isValidBusinessName
import com.wherever.mobile.feature.business.domain.isValidClabe
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.UploadedImage
import com.wherever.mobile.testing.FakeBusinessOnboardingRepository
import com.wherever.mobile.testing.FakeBusinessPhotoRepository
import com.wherever.mobile.testing.FakeLocationProvider
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.TEST_POINT
import com.wherever.mobile.testing.sampleBusinessDraft
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-34: avance por pasos, retomar en `paso_alta`, Guardar y salir, 422 con faltantes y validaciones. */
@OptIn(ExperimentalCoroutinesApi::class)
class BusinessOnboardingViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBusinessOnboardingRepository()
    private val photos =
        FakeBusinessPhotoRepository(Result.Success(UploadedImage("i1", ImageState.PUBLISHED, "u", "t")))
    private val location = FakeLocationProvider(granted = true)
    private var found: Address? = null
    private var typedPoint: GeoPoint? = null
    private val addresses = object : AddressLookup {
        override suspend fun addressAt(point: GeoPoint): Address? = found

        override suspend fun pointOf(address: Address): GeoPoint? = typedPoint
    }

    private fun create() = BusinessOnboardingViewModel(repository, photos, location, addresses)

    @Test
    fun `alta nueva empieza en el registro y Continuar pide nombre y giro`() = runTest {
        val viewModel = create()
        advanceUntilIdle()
        assertEquals(OnboardingStep.REGISTER, viewModel.state.value.step)
        assertFalse(viewModel.state.value.canContinue)

        viewModel.onName("Ca")
        viewModel.onCategory("cafeteria")
        assertFalse(viewModel.state.value.canContinue)
        viewModel.onName("Café Raíz")
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `recorre los pasos y manda cada uno con la version que trae`() = runTest {
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onName("Café Raíz")
        viewModel.onCategory("cafeteria")
        viewModel.next()
        advanceUntilIdle()
        assertEquals(OnboardingStep.LOCATION, viewModel.state.value.step)

        viewModel.onAddress(
            Address(street = "Hidalgo 23", neighborhood = "Centro", city = "Tula", state = "Hidalgo", zip = "42800")
        )
        assertFalse(viewModel.state.value.canContinue)
        viewModel.locate()
        advanceUntilIdle()
        viewModel.next()
        advanceUntilIdle()
        assertEquals(OnboardingStep.OPERATION, viewModel.state.value.step)

        viewModel.onPriceLevel(2)
        viewModel.onAveragePrice("180")
        viewModel.next()
        advanceUntilIdle()
        assertEquals(OnboardingStep.VERIFY, viewModel.state.value.step)
        assertEquals(
            listOf("create:Café Raíz:cafeteria", "alta2:v1", "alta3:v2", "alta5:v3:2:180"),
            repository.calls.drop(1)
        )
    }

    /** nv-100: con el primer negocio el backend pide renovar antes del paso 2; sin renovar, `alta/2` da 403. */
    @Test
    fun `con requiere_refresh renueva la sesion antes de la ubicacion`() = runTest {
        repository.createRequiresRefresh = true
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onName("Café Raíz")
        viewModel.onCategory("cafeteria")

        viewModel.next()
        advanceUntilIdle()

        assertEquals(OnboardingStep.LOCATION, viewModel.state.value.step)
        assertEquals(listOf("create:Café Raíz:cafeteria", "activate"), repository.calls.drop(1))
        assertFalse(viewModel.state.value.draft!!.requiresRefresh)
    }

    @Test
    fun `si renovar falla se queda en el registro y Continuar reintenta sin crear otro negocio`() = runTest {
        repository.createRequiresRefresh = true
        repository.activateResult = Result.Failure(AppError.Network)
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onName("Café Raíz")
        viewModel.onCategory("cafeteria")

        viewModel.next()
        advanceUntilIdle()
        assertEquals(OnboardingStep.REGISTER, viewModel.state.value.step)
        assertEquals(UiText.Res(R.string.business_activate_failed), viewModel.state.value.error)
        assertNotNull("el negocio creado se conserva", viewModel.state.value.draft)
        assertTrue(viewModel.state.value.canContinue)

        repository.activateResult = Result.Success(Unit)
        viewModel.next()
        advanceUntilIdle()

        assertEquals(OnboardingStep.LOCATION, viewModel.state.value.step)
        assertEquals(1, repository.calls.count { it.startsWith("create") })
        assertEquals(2, repository.calls.count { it == "activate" })
    }

    @Test
    fun `retoma en el paso que sigue a paso_alta`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 2)))
        assertEquals(OnboardingStep.OPERATION, create().also { advanceUntilIdle() }.state.value.step)

        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 5)))
        assertEquals(OnboardingStep.VERIFY, create().also { advanceUntilIdle() }.state.value.step)

        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, state = BusinessState.IN_REVIEW)))
        assertEquals(OnboardingStep.DONE, create().also { advanceUntilIdle() }.state.value.step)
    }

    /** nv-59: un negocio aprobado o pausado no es un alta abierta; retomarlo daba 409 `alta_cerrada`. */
    @Test
    fun `un negocio aprobado o pausado no se retoma como borrador`() = runTest {
        for (state in listOf(BusinessState.APPROVED, BusinessState.PAUSED, BusinessState.UNKNOWN)) {
            repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, state = state)))
            val viewModel = create().also { advanceUntilIdle() }

            assertEquals(OnboardingStep.REGISTER, viewModel.state.value.step)
            assertEquals(null, viewModel.state.value.draft)
        }
    }

    @Test
    fun `con uno aprobado y un borrador retoma el borrador`() = runTest {
        repository.mineResult = Result.Success(
            listOf(
                sampleBusinessDraft(step = 6, state = BusinessState.APPROVED).copy(id = "a"),
                sampleBusinessDraft(step = 2, state = BusinessState.DRAFT).copy(id = "d")
            )
        )
        val viewModel = create().also { advanceUntilIdle() }

        assertEquals("d", viewModel.state.value.draft?.id)
        assertEquals(OnboardingStep.OPERATION, viewModel.state.value.step)
    }

    @Test
    fun `Guardar y salir avisa para cerrar sin perder lo guardado`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 2)))
        val viewModel = create()
        advanceUntilIdle()
        viewModel.exit.test {
            viewModel.saveAndExit()
            awaitItem()
        }
        assertFalse(repository.calls.any { it.startsWith("alta") })
    }

    @Test
    fun `enviar pide 3 fotos e INE y comprobante`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 5, photos = 2)))
        val viewModel = create()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.canContinue)

        viewModel.onPhotoPicked("content://foto")
        advanceUntilIdle()
        viewModel.onDataConsent(true)
        advanceUntilIdle()
        DocumentType.entries.forEach {
            viewModel.onDocumentPicked(it, "content://doc")
            advanceUntilIdle()
        }
        assertTrue(viewModel.state.value.canContinue)

        viewModel.next()
        advanceUntilIdle()
        assertEquals(OnboardingStep.DONE, viewModel.state.value.step)
        // nv-99 (D-99a): `publicar` deja el negocio aprobado al momento.
        assertEquals(BusinessState.APPROVED, viewModel.state.value.draft?.state)
        assertEquals(
            listOf("alta4", "alta6", "publish"),
            repository.calls.filter {
                it.startsWith("alta") ||
                    it == "publish"
            }
        )
    }

    @Test
    fun `sin consentimiento de datos del negocio no se suben documentos`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        val viewModel = create()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.hasDataConsent)

        viewModel.onDocumentPicked(DocumentType.INE_FRONT, "content://doc")
        advanceUntilIdle()
        assertTrue(viewModel.state.value.uploadedDocuments.isEmpty())
        assertFalse(repository.calls.contains("consent"))
    }

    /** nv-99 (D-99b): la casilla es local hasta el primer documento. */
    @Test
    fun `la casilla se marca y desmarca sin llamar a la API`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        val viewModel = create()
        advanceUntilIdle()

        viewModel.onDataConsent(true)
        assertTrue(viewModel.state.value.hasDataConsent)
        viewModel.onDataConsent(false)
        assertFalse(viewModel.state.value.hasDataConsent)
        assertFalse(viewModel.state.value.consentLocked)
        assertFalse(repository.calls.contains("consent"))
    }

    @Test
    fun `el primer documento registra el consentimiento y despues no se desmarca`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onDataConsent(true)

        viewModel.onDocumentPicked(DocumentType.INE_FRONT, "content://doc")
        advanceUntilIdle()
        assertEquals(setOf(DocumentType.INE_FRONT), viewModel.state.value.uploadedDocuments)
        assertTrue(viewModel.state.value.consentLocked)

        viewModel.onDataConsent(false)
        assertTrue("ya registrado no se desmarca", viewModel.state.value.hasDataConsent)

        viewModel.onDocumentPicked(DocumentType.INE_BACK, "content://doc")
        advanceUntilIdle()
        assertEquals(1, repository.calls.count { it == "consent" })
    }

    @Test
    fun `si registrar el consentimiento falla el documento no se sube`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        repository.consentResult = Result.Failure(AppError.Network)
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onDataConsent(true)

        viewModel.onDocumentPicked(DocumentType.INE_FRONT, "content://doc")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.uploadedDocuments.isEmpty())
        assertEquals(UiText.Res(R.string.error_network), viewModel.state.value.error)
        assertFalse(viewModel.state.value.consentLocked)
        assertFalse(viewModel.state.value.savingConsent)
        assertEquals(null, viewModel.state.value.uploadingDocument)
    }

    @Test
    fun `con documentos ya guardados el consentimiento viene registrado`() = runTest {
        repository.mineResult = Result.Success(
            listOf(sampleBusinessDraft(step = 6, photos = 3).copy(hasIne = true))
        )
        val viewModel = create()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.consentLocked)
        assertTrue(viewModel.state.value.hasDataConsent)
        viewModel.onDocumentPicked(DocumentType.PROOF_OF_ADDRESS, "content://doc")
        advanceUntilIdle()
        assertFalse(repository.calls.contains("consent"))
    }

    @Test
    fun `422 de publicar lista lo que falta tal cual`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        repository.publishResult = Result.Failure(
            AppError.Validation(
                listOf(FieldError("fotos", "Faltan fotos"), FieldError("documentos", "Falta el comprobante"))
            )
        )
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onDataConsent(true)
        advanceUntilIdle()
        DocumentType.entries.forEach {
            viewModel.onDocumentPicked(it, "content://doc")
            advanceUntilIdle()
        }
        viewModel.next()
        advanceUntilIdle()

        assertEquals(listOf("Faltan fotos", "Falta el comprobante"), viewModel.state.value.missing.map { it.message })
        assertEquals(OnboardingStep.VERIFY, viewModel.state.value.step)
    }

    @Test
    fun `CLABE escrita debe ser valida y llevar titular`() = runTest {
        repository.mineResult = Result.Success(listOf(sampleBusinessDraft(step = 6, photos = 3)))
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onDataConsent(true)
        advanceUntilIdle()
        DocumentType.entries.forEach {
            viewModel.onDocumentPicked(it, "content://doc")
            advanceUntilIdle()
        }
        viewModel.onClabe("002010077777777771")
        assertFalse(viewModel.state.value.canContinue)
        viewModel.onHolder("Osmar Reséndiz")
        assertTrue(viewModel.state.value.canContinue)
        viewModel.onClabe("002010077777777770")
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun `estoy en mi negocio reemplaza la direccion aunque este editada`() = runTest {
        found = Address(
            street = "Rio Guadalquivir 39",
            neighborhood = "Vista Hermosa",
            city = "Tepeji del Rio",
            state = "Hidalgo"
        )
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onAddress(Address(neighborhood = "La Romera", zip = "42850"))
        viewModel.locate()
        advanceUntilIdle()

        // nv-98, D-98f: todo se reemplaza; el C.P., que el Geocoder no trae, se conserva.
        val address = viewModel.state.value.address
        assertEquals("Rio Guadalquivir 39", address.street)
        assertEquals("Vista Hermosa", address.neighborhood)
        assertEquals("Tepeji del Rio", address.city)
        assertEquals("42850", address.zip)
        assertNotNull(viewModel.state.value.point)
    }

    @Test
    fun `gps con radio corto es precisa y la red es aproximada`() = runTest {
        location.precise = true
        location.point = GeoPoint(TEST_POINT.lat, TEST_POINT.lng, accuracyM = 12)
        val viewModel = create()
        advanceUntilIdle()
        viewModel.locate()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.approximate)

        // nv-98, D-98b: la red no cuenta como precisa aunque diga ±12 m.
        location.precise = false
        viewModel.locate()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.approximate)

        location.precise = true
        location.point = GeoPoint(TEST_POINT.lat, TEST_POINT.lng, accuracyM = 350)
        viewModel.locate()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.approximate)
    }

    @Test
    fun `avisa si la ubicacion queda lejos de la direccion escrita`() = runTest {
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onAddress(Address(street = "Hidalgo 23", city = "Tula"))

        // A unos 1.1 km: avisa (D-98g).
        typedPoint = GeoPoint(TEST_POINT.lat + 0.01, TEST_POINT.lng)
        viewModel.locate()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.farFromAddress)

        // Editar la dirección quita el aviso; a unos 110 m ya no avisa.
        viewModel.onAddress(Address(street = "Hidalgo 23", city = "Tula"))
        assertFalse(viewModel.state.value.farFromAddress)
        typedPoint = GeoPoint(TEST_POINT.lat + 0.001, TEST_POINT.lng)
        viewModel.locate()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.farFromAddress)
    }

    @Test
    fun `sin direccion del geocoder solo guarda la ubicacion`() = runTest {
        val viewModel = create()
        advanceUntilIdle()
        viewModel.locate()
        advanceUntilIdle()

        assertEquals(Address(), viewModel.state.value.address)
        assertNotNull(viewModel.state.value.point)
    }

    @Test
    fun `un 422 de la direccion dice el campo`() = runTest {
        repository.saveLocationResult = Result.Failure(
            AppError.Validation(listOf(FieldError("numero", "debe tener de 1 a 80 caracteres")), "datos inválidos")
        )
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onName("Café Raíz")
        viewModel.onCategory("cafeteria")
        viewModel.next()
        advanceUntilIdle()
        viewModel.onAddress(
            Address(street = "Hidalgo 23", neighborhood = "Centro", city = "Tula", state = "Hidalgo", zip = "42800")
        )
        viewModel.locate()
        advanceUntilIdle()
        viewModel.next()
        advanceUntilIdle()

        assertEquals(
            listOf(MissingItem("debe tener de 1 a 80 caracteres", R.string.business_street_label)),
            viewModel.state.value.missing
        )
    }

    @Test
    fun `sin numero en la calle no se puede continuar`() = runTest {
        val viewModel = create()
        advanceUntilIdle()
        viewModel.onName("Café Raíz")
        viewModel.onCategory("cafeteria")
        viewModel.next()
        advanceUntilIdle()
        viewModel.onAddress(
            Address(street = "Hidalgo", neighborhood = "Centro", city = "Tula", state = "Hidalgo", zip = "42800")
        )
        viewModel.locate()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.address.missingNumber)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun `sin ubicacion lo explica`() = runTest {
        location.point = null
        val viewModel = create()
        advanceUntilIdle()
        viewModel.locate()
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)
    }

    @Test
    fun `validaciones del alta`() {
        assertFalse(isValidBusinessName("Ca"))
        assertTrue(isValidBusinessName("Café"))
        assertFalse(isValidBusinessName("x".repeat(61)))
        assertTrue(isValidClabe("002010077777777771"))
        assertFalse(isValidClabe("002010077777777770"))
        assertFalse(isValidClabe("12345"))
        val viewModel = BusinessOnboardingViewModel(repository, photos, location, addresses)
        viewModel.onDescription("a".repeat(DESCRIPTION_MAX + 10))
        assertEquals(DESCRIPTION_MAX, viewModel.state.value.description.length)
    }
}
