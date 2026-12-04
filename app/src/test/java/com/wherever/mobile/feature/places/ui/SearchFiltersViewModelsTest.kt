package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.domain.FavoritePlace
import com.wherever.mobile.feature.places.domain.PlaceCount
import com.wherever.mobile.feature.places.domain.PlaceFilters
import com.wherever.mobile.feature.places.domain.SortOrder
import com.wherever.mobile.testing.FakeLocationProvider
import com.wherever.mobile.testing.FakePlacesRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.NETWORK_FAILURE
import com.wherever.mobile.testing.TEST_POINT
import com.wherever.mobile.testing.samplePlace
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-84: 31_Filtros con «Ver N lugares», «Borrar vistos» y el buscador de 35_Favoritos. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchFiltersViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val places = FakePlacesRepository()

    private fun TestScope.explore(granted: Boolean = false, args: Map<String, Any?> = emptyMap()): ExploreViewModel {
        val vm = ExploreViewModel(places, FakeLocationProvider(granted = granted), SavedStateHandle(args))
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `abrir filtros parte de los puestos y cuenta enseguida`() = runTest(mainDispatcher.dispatcher) {
        val vm = explore(args = mapOf("seal" to true))

        vm.openFilters()
        runCurrent()

        val sheet = vm.state.value.filterSheet!!
        assertTrue(sheet.draft.seal)
        assertEquals(PlaceCount(24, exact = true), sheet.count)
        assertFalse(sheet.counting)
        assertEquals(listOf(PlaceFilters(seal = true) to null), places.countCalls)
    }

    @Test
    fun `cambiar un filtro espera la pausa y cuenta una sola vez`() = runTest(mainDispatcher.dispatcher) {
        val vm = explore(granted = true)
        vm.openFilters()
        advanceUntilIdle()
        places.countCalls.clear()

        vm.draftToggle(FilterFlag.OPEN_NOW)
        vm.draftMaxPrice(2)
        advanceTimeBy(COUNT_DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertTrue(places.countCalls.isEmpty())
        assertTrue(vm.state.value.filterSheet!!.counting)

        advanceUntilIdle()

        assertEquals(listOf(PlaceFilters(openNow = true, maxPriceLevel = 2) to TEST_POINT), places.countCalls)
        // Armar no cambia la lista hasta «Ver N lugares».
        assertEquals(PlaceFilters(), vm.state.value.filters)
    }

    @Test
    fun `ver lugares aplica lo armado, cierra y recarga la lista`() = runTest(mainDispatcher.dispatcher) {
        val vm = explore(granted = true)
        vm.onOrder(SortOrder.RATING)
        advanceUntilIdle()
        vm.openFilters()
        vm.draftCategory("cafeteria")
        vm.draftNearby()
        advanceUntilIdle()
        places.listCalls.clear()

        vm.applyFilters()
        advanceUntilIdle()

        val applied =
            PlaceFilters(category = "cafeteria", radiusMeters = NEARBY_RADIUS_METERS, order = SortOrder.RATING)
        assertNull(vm.state.value.filterSheet)
        assertEquals(applied, vm.state.value.filters)
        assertEquals(listOf(applied to null), places.listCalls)
    }

    @Test
    fun `limpiar deja el orden y cerrar no aplica nada`() = runTest(mainDispatcher.dispatcher) {
        val vm = explore()
        vm.onOrder(SortOrder.RATING)
        vm.onToggle(FilterFlag.SEAL)
        advanceUntilIdle()
        vm.openFilters()

        vm.clearDraft()
        advanceUntilIdle()
        assertEquals(PlaceFilters(order = SortOrder.RATING), vm.state.value.filterSheet!!.draft)

        vm.closeFilters()
        assertNull(vm.state.value.filterSheet)
        assertEquals(PlaceFilters(seal = true, order = SortOrder.RATING), vm.state.value.filters)
    }

    @Test
    fun `sin conteo o con texto escrito el boton no lleva numero`() = runTest(mainDispatcher.dispatcher) {
        places.countResult = NETWORK_FAILURE
        val vm = explore()
        vm.openFilters()
        advanceUntilIdle()
        assertNull(vm.state.value.filterSheet!!.count)
        assertFalse(vm.state.value.filterSheet!!.counting)
        vm.closeFilters()

        // Con texto la lista viene de `/lugares/buscar`: contar daría otro número.
        places.countResult = Result.Success(PlaceCount(24, exact = true))
        places.countCalls.clear()
        vm.onQueryChange("tacos")
        advanceUntilIdle()
        vm.openFilters()
        advanceUntilIdle()
        assertNull(vm.state.value.filterSheet!!.count)
        assertTrue(places.countCalls.isEmpty())
    }

    @Test
    fun `mil o mas llega como aproximado`() = runTest(mainDispatcher.dispatcher) {
        places.countResult = Result.Success(PlaceCount(1000, exact = false))
        val vm = explore()
        vm.openFilters()
        advanceUntilIdle()

        assertEquals(PlaceCount(1000, exact = false), vm.state.value.filterSheet!!.count)
    }

    @Test
    fun `cuantos filtros hay puestos sin contar el orden`() {
        assertEquals(0, PlaceFilters(order = SortOrder.PRICE).activeCount())
        assertEquals(3, PlaceFilters(category = "bar", openNow = true, radiusMeters = 2_000).activeCount())
    }

    @Test
    fun `borrar vistos los quita y vuelven si la API falla`() = runTest(mainDispatcher.dispatcher) {
        places.recentlyViewedResult = Result.Success(listOf(samplePlace("v1")))
        val vm = explore()
        assertEquals(1, vm.state.value.recentlyViewed.size)

        places.clearViewedResult = NETWORK_FAILURE
        vm.clearRecentlyViewed()
        runCurrent()
        assertEquals(listOf("v1"), vm.state.value.recentlyViewed.map { it.id })
        assertNotNull(vm.state.value.notice)

        places.clearViewedResult = Result.Success(Unit)
        vm.clearRecentlyViewed()
        advanceUntilIdle()
        assertTrue(vm.state.value.recentlyViewed.isEmpty())
        assertNull(vm.state.value.notice)
        assertEquals(2, places.viewedCleared)
    }

    @Test
    fun `buscar en favoritos espera dos letras y la pausa`() = runTest(mainDispatcher.dispatcher) {
        places.searchFavoritesResult = Result.Success(listOf(FavoritePlace("p2", "Cafetería Benza", null, null, null)))
        val vm = FavoritesViewModel(places)
        vm.load()
        advanceUntilIdle()

        vm.onQueryChange("c")
        advanceUntilIdle()
        assertTrue(places.favoriteSearches.isEmpty())
        assertEquals(listOf("p1"), vm.state.value.shown.map { it.id })

        vm.onQueryChange("ca")
        vm.onQueryChange("caf ")
        advanceTimeBy(FAVORITES_SEARCH_DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertTrue(vm.state.value.searching)
        assertTrue(places.favoriteSearches.isEmpty())

        advanceUntilIdle()
        assertEquals(listOf("caf"), places.favoriteSearches)
        assertEquals(listOf("p2"), vm.state.value.shown.map { it.id })

        // Borrar el texto regresa a la lista completa sin pedir nada.
        vm.onQueryChange("")
        advanceUntilIdle()
        assertEquals(listOf("p1"), vm.state.value.shown.map { it.id })
        assertNull(vm.state.value.results)
    }

    @Test
    fun `sin coincidencias en favoritos y quitar uno desde la busqueda`() = runTest(mainDispatcher.dispatcher) {
        val vm = FavoritesViewModel(places)
        vm.load()
        advanceUntilIdle()

        vm.onQueryChange("café")
        advanceUntilIdle()
        assertFalse(vm.state.value.noMatches)
        vm.remove("p1")
        advanceUntilIdle()
        assertTrue(vm.state.value.noMatches)
        assertTrue(vm.state.value.items.isEmpty())

        places.searchFavoritesResult = NETWORK_FAILURE
        vm.onQueryChange("zz")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
    }
}
