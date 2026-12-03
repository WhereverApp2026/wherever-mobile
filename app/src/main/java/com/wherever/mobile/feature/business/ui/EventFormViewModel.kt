package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.business.domain.BusinessProfileRepository
import com.wherever.mobile.feature.business.domain.CENTS
import com.wherever.mobile.feature.business.domain.isValidTime
import com.wherever.mobile.feature.events.domain.EVENT_DESCRIPTION_MAX
import com.wherever.mobile.feature.events.domain.EVENT_MAX_DAYS
import com.wherever.mobile.feature.events.domain.EVENT_TITLE_MAX
import com.wherever.mobile.feature.events.domain.EventChange
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.domain.EventsRepository
import com.wherever.mobile.feature.events.domain.NewEvent
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** El diseño solo pide la hora de inicio y la API exige `fin` (specs/nv-86 §3). */
private val DEFAULT_DURATION: Duration = Duration.ofHours(2)

/** La API acepta hasta 1 000 000 de pesos. */
private const val PRICE_MAX_CHARS = 6
private const val HH_MM = 5
private val HOUR = DateTimeFormatter.ofPattern("HH:mm")

data class EventFormUiState(
    val loading: Boolean = false,
    /** El evento que se edita; `null` = nuevo. */
    val original: EventDetail? = null,
    val title: String = "",
    val description: String = "",
    val date: LocalDate? = null,
    val time: String = "",
    /** Pesos; vacío o 0 = gratis. */
    val price: String = "",
    val photoUrl: String? = null,
    val uploading: Boolean = false,
    val saving: Boolean = false,
    /** No se pudo leer el evento a editar: no hay formulario. */
    val loadError: UiText? = null,
    val error: UiText? = null
) {
    val startsAt: Instant?
        get() = date?.takeIf { isValidTime(time) }?.atTime(LocalTime.parse(time))?.atZone(BUSINESS_ZONE)?.toInstant()

    val priceCents: Long get() = (price.toLongOrNull() ?: 0) * CENTS

    val canSave: Boolean
        get() = !loading && !saving && !uploading && title.isNotBlank() && startsAt != null
}

/** 117 «Nuevo evento» (specs/nv-86); con un evento elegido en 116 también edita, cancela y borra. */
@Suppress("TooManyFunctions") // Un evento por control del formulario.
@HiltViewModel
class EventFormViewModel @Inject constructor(
    private val profiles: BusinessProfileRepository,
    private val events: EventsRepository,
    private val uploads: PhotoRepository,
    private val clock: Clock
) : ViewModel() {
    private val mutableState = MutableStateFlow(EventFormUiState())
    val state: StateFlow<EventFormUiState> = mutableState.asStateFlow()

    /** Termina con `true` si lo guardado quedó en revisión. */
    private val doneChannel = Channel<Boolean>(Channel.BUFFERED)
    val done = doneChannel.receiveAsFlow()

    fun today(): LocalDate = LocalDate.now(clock.withZone(BUSINESS_ZONE))

    /** Hasta donde 116 lo puede listar. */
    fun lastDay(): LocalDate = today().plusDays(EVENT_MAX_DAYS.toLong())

    /** Carga el evento a editar una sola vez: al girar la pantalla no se pierde lo escrito. */
    fun start(eventId: String?) {
        if (eventId == null || state.value.original != null || state.value.loading) return
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val result = events.detail(eventId)
            mutableState.update {
                when (result) {
                    is Result.Success -> result.data.toForm()
                    is Result.Failure -> it.copy(loading = false, loadError = result.error.toUiText())
                }
            }
        }
    }

    fun onTitle(text: String) = mutableState.update { it.copy(title = text.take(EVENT_TITLE_MAX)) }

    fun onDescription(text: String) = mutableState.update { it.copy(description = text.take(EVENT_DESCRIPTION_MAX)) }

    fun onDate(date: LocalDate) = mutableState.update { it.copy(date = date) }

    fun onTime(text: String) = mutableState.update { it.copy(time = text.take(HH_MM)) }

    fun onPrice(text: String) = mutableState.update {
        it.copy(price = text.filter(Char::isDigit).take(PRICE_MAX_CHARS))
    }

    /** `foto_url` solo acepta fotos ya publicadas. */
    fun onPhoto(source: String?) {
        if (source == null || state.value.uploading) return
        mutableState.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            val result = uploads.upload(source)
            mutableState.update {
                when (result) {
                    is Result.Failure -> it.copy(uploading = false, error = result.error.toUiText())
                    is Result.Success -> when (result.data.state) {
                        ImageState.PUBLISHED -> it.copy(uploading = false, photoUrl = result.data.url ?: it.photoUrl)
                        ImageState.REJECTED -> it.copy(uploading = false, error = UiText.Res(R.string.photo_rejected))
                        ImageState.IN_REVIEW -> it.copy(
                            uploading = false,
                            error = UiText.Res(R.string.biz_photo_in_review)
                        )
                    }
                }
            }
        }
    }

    fun save(businessId: String) {
        val form = state.value
        val startsAt = form.startsAt
        if (!form.canSave || startsAt == null) return
        val original = form.original
        submit {
            if (original ==
                null
            ) {
                create(businessId, form, startsAt)
            } else {
                events.update(original, form.changes(original))
            }
        }
    }

    fun cancelEvent() {
        val original = state.value.original ?: return
        submit { events.cancel(original) }
    }

    fun deleteEvent() {
        val original = state.value.original ?: return
        submit {
            when (val result = events.delete(original)) {
                is Result.Success -> Result.Success(null)
                is Result.Failure -> result
            }
        }
    }

    @Suppress("ReturnCount") // Dos salidas tempranas: sin perfil y sin ubicación.
    private suspend fun create(businessId: String, form: EventFormUiState, startsAt: Instant): Result<EventDetail> {
        val profile = when (val result = profiles.profile(businessId)) {
            is Result.Failure -> return result
            is Result.Success -> result.data
        }
        val location = profile.location
        val address = profile.address
        // Sin ubicación el negocio aún no está aprobado y la API tampoco lo deja publicar.
        if (location == null || address == null) return Result.Failure(AppError.Forbidden())
        return events.create(
            NewEvent(
                businessId = businessId,
                title = form.title.trim(),
                description = form.description.trim(),
                location = location,
                address = address,
                startsAt = startsAt,
                endsAt = startsAt.plus(DEFAULT_DURATION),
                priceCents = form.priceCents,
                photoUrl = form.photoUrl
            )
        )
    }

    private fun submit(call: suspend () -> Result<EventDetail?>) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = call()) {
                is Result.Success -> {
                    mutableState.update { it.copy(saving = false) }
                    doneChannel.send(result.data?.inReview == true)
                }
                // Lo escrito no se pierde.
                is Result.Failure -> mutableState.update { it.copy(saving = false, error = result.error.message()) }
            }
        }
    }

    private fun AppError.message(): UiText = when (this) {
        is AppError.Forbidden -> UiText.Res(R.string.biz_event_forbidden)
        is AppError.Conflict -> UiText.Res(R.string.biz_event_conflict)
        else -> toUiText()
    }
}

/** Solo lo que cambió; al mover la fecha se conserva la duración. */
private fun EventFormUiState.changes(original: EventDetail): EventChange {
    val start = startsAt?.takeIf { it != original.startsAt }
    return EventChange(
        title = title.trim().takeIf { it != original.title },
        description = description.trim().takeIf { it != original.description },
        startsAt = start,
        endsAt = start?.plus(Duration.between(original.startsAt, original.endsAt)),
        priceCents = priceCents.takeIf { it / CENTS != original.priceCents / CENTS },
        photoUrl = photoUrl?.takeIf { it != original.photoUrl }
    )
}

private fun EventDetail.toForm(): EventFormUiState {
    val local = startsAt.atZone(BUSINESS_ZONE)
    return EventFormUiState(
        original = this,
        title = title,
        description = description,
        date = local.toLocalDate(),
        time = local.format(HOUR),
        price = if (priceCents == 0L) "" else (priceCents / CENTS).toString(),
        photoUrl = photoUrl
    )
}
