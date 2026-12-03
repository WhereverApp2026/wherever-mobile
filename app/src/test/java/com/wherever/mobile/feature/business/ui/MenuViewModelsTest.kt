package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.business.domain.BusinessMenuRepository
import com.wherever.mobile.feature.business.domain.NewDish
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.UploadedImage
import com.wherever.mobile.feature.places.ui.PlaceMenuViewModel
import com.wherever.mobile.feature.places.ui.sampleMenu
import com.wherever.mobile.testing.FakePhotoRepository
import com.wherever.mobile.testing.FakePlacesRepository
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-85 (Unit): 112, 113, 114 y 115. */
@OptIn(ExperimentalCoroutinesApi::class)
class MenuViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val places = FakePlacesRepository()
    private val menu = FakeBusinessMenuRepository()
    private val photos =
        FakePhotoRepository(Result.Success(UploadedImage("img1", ImageState.PUBLISHED, "https://img/1.jpg", null)))

    @Test
    fun `112 filtra por seccion y abre y cierra el detalle`() = runTest {
        places.menuResult = Result.Success(sampleMenu())
        val vm = PlaceMenuViewModel(SavedStateHandle(mapOf("placeId" to "p1", "placeName" to "Café")), places)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.visible.size)
        vm.onSection("Cocina")
        val dish = vm.state.value.visible.single().items.single()
        vm.open(dish)
        assertEquals("Chilaquiles", vm.state.value.dish?.name)
        vm.closeDish()
        assertNull(vm.state.value.dish)
    }

    @Test
    fun `112 muestra el error y reintenta`() = runTest {
        places.menuResult = Result.Failure(AppError.Network)
        val vm = PlaceMenuViewModel(SavedStateHandle(mapOf("placeId" to "p1")), places)
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        places.menuResult = Result.Success(sampleMenu())
        vm.load()
        advanceUntilIdle()
        assertNull(vm.state.value.error)
    }

    @Test
    fun `114 cuenta los productos, y sin aprobar avisa en lugar de dar error`() = runTest {
        places.menuResult = Result.Success(sampleMenu())
        val vm = BusinessMenuViewModel(places)
        vm.load("n1")
        advanceUntilIdle()
        assertEquals(3, vm.state.value.dishes)

        places.menuResult = Result.Failure(AppError.NotFound())
        vm.load("n1")
        advanceUntilIdle()
        assertTrue(vm.state.value.notPublic)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `115 valida, acepta coma decimal y guarda con la foto publicada`() = runTest {
        val vm = DishFormViewModel(menu, photos)
        vm.onName("Latte")
        vm.onSection("Café")
        assertFalse(vm.state.value.canSave)
        vm.onPrice("62,50")
        vm.onPrice("62.505")
        assertEquals("62.50", vm.state.value.price)
        vm.toggleTag("picante")
        vm.onPhoto("content://foto")
        advanceUntilIdle()
        vm.save("n1")
        vm.saved.first()
        assertEquals(NewDish("Café", "Latte", "", 62.5, listOf("picante"), "img1"), menu.created.single())
    }

    @Test
    fun `115 no adjunta una foto en revision y explica el tope de 200`() = runTest {
        photos.result = Result.Success(UploadedImage("img2", ImageState.IN_REVIEW, null, null))
        menu.result = Result.Failure(AppError.Conflict("limite_menu"))
        val vm = DishFormViewModel(menu, photos)
        vm.onPhoto("content://foto")
        advanceUntilIdle()
        assertNull(vm.state.value.photo)
        assertEquals(UiText.Res(R.string.biz_photo_in_review), vm.state.value.error)

        vm.onName("Latte")
        vm.onSection("Café")
        vm.onPrice("62")
        vm.save("n1")
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.biz_menu_limit), vm.state.value.error)
        assertEquals("Latte", vm.state.value.name)
    }
}

private class FakeBusinessMenuRepository : BusinessMenuRepository {
    var result: Result<Unit> = Result.Success(Unit)
    val created = mutableListOf<NewDish>()

    override suspend fun create(businessId: String, dish: NewDish): Result<Unit> {
        created += dish
        return result
    }
}
