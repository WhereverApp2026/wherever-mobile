package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.events.domain.EventChange
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.domain.EventsRepository
import com.wherever.mobile.feature.events.domain.NewEvent
import com.wherever.mobile.feature.events.ui.EventDetailViewModel
import com.wherever.mobile.feature.events.ui.sampleEvent
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.UploadedImage
import com.wherever.mobile.testing.FakeBusinessProfileRepository
import com.wherever.mobile.testing.FakePhotoRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleBizProfile
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** nv-86 (Unit): detalle del cliente, 116 y 117. */
@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val events = FakeEventsRepository()
    private val profiles = FakeBusinessProfileRepository()
    private val photos =
        FakePhotoRepository(Result.Success(UploadedImage("img1", ImageState.PUBLISHED, "https://img/1.jpg", null)))
    private val clock = Clock.fixed(Instant.parse("2026-11-20T18:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        profiles.profileResult =
            Result.Success(sampleBizProfile().copy(address = "Juárez 12", location = GeoPoint(19.4, -99.1)))
    }

    private fun form() = EventFormViewModel(profiles, events, photos, clock)

    @Test
    fun `el detalle de un evento que ya no esta lo dice`() = runTest {
        events.detailResult = Result.Failure(AppError.NotFound())
        val vm = EventDetailViewModel(SavedStateHandle(mapOf("id" to "e1")), events)
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.event_gone), vm.state.value.error)
        events.detailResult = Result.Success(sampleEvent())
        vm.load()
        advanceUntilIdle()
        assertEquals("Noche de jazz", vm.state.value.event?.title)
    }

    @Test
    fun `116 lista los del negocio en su ubicacion`() = runTest {
        val vm = BusinessEventsViewModel(profiles, events)
        vm.load("n1")
        advanceUntilIdle()
        assertEquals(1, vm.state.value.events.size)
        assertEquals("upcoming:n1:19.4", events.calls.single())
    }

    @Test
    fun `117 pide nombre, fecha y hora, y manda fin dos horas despues y gratis en cero`() = runTest {
        val vm = form()
        vm.onTitle("Jazz")
        vm.onDate(LocalDate.of(2026, 11, 27))
        vm.onTime("2")
        assertFalse(vm.state.value.canSave)
        vm.onTime("20:00")
        vm.onPhoto("content://foto")
        advanceUntilIdle()
        vm.save("n1")
        assertTrue(vm.done.first())
        val sent = events.created.single()
        assertEquals(Instant.parse("2026-11-28T02:00:00Z"), sent.startsAt)
        assertEquals(Duration.ofHours(2), Duration.between(sent.startsAt, sent.endsAt))
        assertEquals(0L, sent.priceCents)
        assertEquals("Juárez 12", sent.address)
        assertEquals("https://img/1.jpg", sent.photoUrl)
    }

    @Test
    fun `117 edita mandando solo lo que cambio`() = runTest {
        val vm = form()
        vm.start("e1")
        advanceUntilIdle()
        assertEquals("20:00", vm.state.value.time)
        assertEquals("150", vm.state.value.price)
        vm.onTime("21:00")
        vm.save("n1")
        vm.done.first()
        assertEquals(
            EventChange(
                startsAt = Instant.parse("2026-11-28T03:00:00Z"),
                endsAt = Instant.parse("2026-11-28T05:00:00Z")
            ),
            events.changes.single()
        )
    }

    @Test
    fun `117 cancela y borra, y un conflicto se explica`() = runTest {
        val vm = form()
        vm.start("e1")
        advanceUntilIdle()
        vm.cancelEvent()
        assertFalse(vm.done.first())
        vm.deleteEvent()
        assertFalse(vm.done.first())
        assertTrue("cancel:e1" in events.calls)
        assertTrue("delete:e1" in events.calls)

        events.deleteResult = Result.Failure(AppError.Conflict())
        vm.deleteEvent()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.biz_event_conflict), vm.state.value.error)
    }

    @Test
    fun `117 sin ubicacion del negocio no manda el evento`() = runTest {
        profiles.profileResult = Result.Success(sampleBizProfile())
        val vm = form()
        vm.onTitle("Jazz")
        vm.onDate(LocalDate.of(2026, 11, 27))
        vm.onTime("20:00")
        vm.save("n1")
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.biz_event_forbidden), vm.state.value.error)
        assertTrue(events.created.isEmpty())
    }
}

private class FakeEventsRepository : EventsRepository {
    val calls = mutableListOf<String>()
    val created = mutableListOf<NewEvent>()
    val changes = mutableListOf<EventChange>()
    var detailResult: Result<EventDetail> = Result.Success(sampleEvent())
    var deleteResult: Result<Unit> = Result.Success(Unit)

    override suspend fun upcoming(businessId: String, near: GeoPoint): Result<List<EventDetail>> {
        calls += "upcoming:$businessId:${near.lat}"
        return Result.Success(listOf(sampleEvent()))
    }

    override suspend fun detail(id: String): Result<EventDetail> = detailResult

    override suspend fun create(event: NewEvent): Result<EventDetail> {
        created += event
        return Result.Success(sampleEvent().copy(inReview = true))
    }

    override suspend fun update(event: EventDetail, change: EventChange): Result<EventDetail> {
        changes += change
        return Result.Success(event)
    }

    override suspend fun cancel(event: EventDetail): Result<EventDetail> {
        calls += "cancel:${event.id}"
        return Result.Success(event.copy(cancelled = true))
    }

    override suspend fun delete(event: EventDetail): Result<Unit> {
        calls += "delete:${event.id}"
        return deleteResult
    }
}
