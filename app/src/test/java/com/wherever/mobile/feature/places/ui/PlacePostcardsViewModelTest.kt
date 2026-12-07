package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.domain.PlacePostcardPage
import com.wherever.mobile.testing.FakePlaceSocialRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.NETWORK_FAILURE
import com.wherever.mobile.testing.samplePlacePostcard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** specs/nv-78: galería de postales públicas del lugar. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlacePostcardsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val social = FakePlaceSocialRepository()

    private fun TestScope.gallery(): PlacePostcardsViewModel {
        val vm = PlacePostcardsViewModel(
            SavedStateHandle(mapOf("placeId" to "p1", "placeName" to "Café Madero")),
            social
        )
        advanceUntilIdle()
        return vm
    }

    private fun page(next: String?, vararg ids: String) =
        Result.Success(PlacePostcardPage(ids.map { samplePlacePostcard(it) }, next))

    @Test
    fun `abre la primera pagina y pagina con el cursor sin repetir`() = runTest(mainDispatcher.dispatcher) {
        social.pages[null] = page("k2", "c1", "c2")
        social.pages["k2"] = page(null, "c2", "c3")

        val vm = gallery()
        assertEquals("Café Madero", vm.state.value.placeName)
        assertEquals("k2", vm.state.value.cursor)

        vm.loadMore()
        advanceUntilIdle()

        assertEquals(listOf("c1", "c2", "c3"), vm.state.value.items.map { it.id })
        assertNull(vm.state.value.cursor)
        assertEquals(listOf(null, "k2"), social.postcardCalls.map { it.second })
        assertTrue(social.postcardCalls.all { it.first == "p1" && it.third == POSTCARD_PAGE })

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(2, social.postcardCalls.size)
    }

    @Test
    fun `sin postales queda vacia y sin error`() = runTest(mainDispatcher.dispatcher) {
        val state = gallery().state.value

        assertFalse(state.loading)
        assertTrue(state.items.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun `un error al abrir se reintenta y uno al paginar deja la lista`() = runTest(mainDispatcher.dispatcher) {
        social.pages[null] = NETWORK_FAILURE
        val vm = gallery()
        assertNotNull(vm.state.value.error)

        social.pages[null] = Result.Success(PlacePostcardPage(listOf(samplePlacePostcard("c1")), "k2"))
        vm.load()
        advanceUntilIdle()
        assertNull(vm.state.value.error)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(listOf("c1"), vm.state.value.items.map { it.id })
        assertNotNull(vm.state.value.moreError)
        assertEquals("k2", vm.state.value.cursor)
        assertFalse(vm.state.value.loadingMore)
    }
}
