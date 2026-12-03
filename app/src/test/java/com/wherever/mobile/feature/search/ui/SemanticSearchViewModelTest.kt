package com.wherever.mobile.feature.search.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.places.domain.SemanticPlace
import com.wherever.mobile.feature.places.domain.SemanticResult
import com.wherever.mobile.feature.places.domain.SemanticSearchRepository
import com.wherever.mobile.feature.places.domain.SemanticSource
import com.wherever.mobile.testing.FakeLocationProvider
import com.wherever.mobile.testing.MainDispatcherRule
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

private class FakeSemanticRepository : SemanticSearchRepository {
    var result: Result<SemanticResult> = Result.Success(SemanticResult(SemanticSource.MEANING, null, emptyList()))
    val queries = mutableListOf<String>()

    override suspend fun search(query: String): Result<SemanticResult> {
        queries += query
        return result
    }
}

private fun card(id: String, location: GeoPoint? = null) = PlaceCard(
    id = id,
    name = "Café $id",
    category = "cafeteria",
    priceLevel = 1,
    averagePrice = 90,
    rating = 0.0,
    reviews = 0,
    coverUrl = null,
    distanceMeters = null,
    openNow = true,
    location = location
)

/** nv-89 (Unit): 120 «Buscar por significado». */
@OptIn(ExperimentalCoroutinesApi::class)
class SemanticSearchViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeSemanticRepository()

    private fun viewModel(query: String = "", location: FakeLocationProvider = FakeLocationProvider()) =
        SemanticSearchViewModel(SavedStateHandle(mapOf("query" to query)), repository, location)

    @Test
    fun `no busca con cada tecla, solo al confirmar`() = runTest {
        val vm = viewModel()
        vm.onQueryChange("un lugar tranquilo")
        advanceUntilIdle()
        assertTrue(repository.queries.isEmpty())
        assertFalse(vm.state.value.searched)

        vm.search()
        advanceUntilIdle()
        assertEquals(listOf("un lugar tranquilo"), repository.queries)
        assertTrue(vm.state.value.emptyResults)
    }

    @Test
    fun `con texto de 19_Buscar busca al abrir`() = runTest {
        repository.result = Result.Success(
            SemanticResult(SemanticSource.MEANING, null, listOf(SemanticPlace(card("a"), 0.89)))
        )
        val vm = viewModel(query = " café para trabajar ")
        advanceUntilIdle()

        assertEquals(listOf("café para trabajar"), repository.queries)
        assertEquals(0.89, vm.state.value.places.single().affinity!!, 0.0)
        assertNull(vm.state.value.notice)
    }

    @Test
    fun `un Enter del teclado busca y no deja el salto de linea`() = runTest {
        val vm = viewModel()
        vm.onQueryChange("tacos baratos\n")
        advanceUntilIdle()
        assertEquals(listOf("tacos baratos"), repository.queries)
        assertEquals("tacos baratos ", vm.state.value.query)
    }

    @Test
    fun `menos de dos letras no llama a la API`() = runTest {
        val vm = viewModel()
        vm.onQueryChange("a")
        vm.search()
        advanceUntilIdle()
        assertTrue(repository.queries.isEmpty())
        assertFalse(vm.state.value.canSearch)
    }

    @Test
    fun `fuente de reglas muestra el aviso y los resultados`() = runTest {
        repository.result = Result.Success(
            SemanticResult(SemanticSource.RULES, "Búsqueda por palabras", listOf(SemanticPlace(card("a"), null)))
        )
        val vm = viewModel(query = "tacos baratos")
        advanceUntilIdle()

        assertEquals(SemanticSource.RULES, vm.state.value.source)
        assertEquals("Búsqueda por palabras", vm.state.value.notice)
        assertEquals(1, vm.state.value.places.size)
    }

    @Test
    fun `si la busqueda siguiente falla se quita el aviso anterior`() = runTest {
        repository.result = Result.Success(SemanticResult(SemanticSource.RULES, "Búsqueda por palabras", emptyList()))
        val vm = viewModel(query = "tacos baratos")
        advanceUntilIdle()
        repository.result = Result.Failure(AppError.RateLimited(60, null, null))
        vm.search()
        advanceUntilIdle()

        assertNotNull(vm.state.value.error)
        assertNull(vm.state.value.notice)
    }

    @Test
    fun `con permiso calcula la distancia y sin permiso no`() = runTest {
        val far = GeoPoint(20.0570, -99.3372)
        repository.result = Result.Success(
            SemanticResult(SemanticSource.MEANING, null, listOf(SemanticPlace(card("a", far), 0.9)))
        )
        val near = GeoPoint(20.0570, -99.3322)
        val with = viewModel("café", FakeLocationProvider(granted = true, point = near))
        advanceUntilIdle()
        val meters = with.state.value.places.single().place.distanceMeters
        assertNotNull(meters)
        assertEquals(522.0, meters!!, 10.0)

        val without = viewModel("café", FakeLocationProvider(granted = false, point = near))
        advanceUntilIdle()
        assertNull(without.state.value.places.single().place.distanceMeters)
    }

    @Test
    fun `limite de peticiones deja el error y reintentar vuelve a buscar`() = runTest {
        repository.result = Result.Failure(AppError.RateLimited(60, null, null))
        val vm = viewModel(query = "café")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.emptyResults)

        repository.result = Result.Success(SemanticResult(SemanticSource.MEANING, null, emptyList()))
        vm.search()
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(2, repository.queries.size)
    }
}
