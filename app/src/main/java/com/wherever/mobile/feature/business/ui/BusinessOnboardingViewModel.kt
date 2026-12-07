package com.wherever.mobile.feature.business.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.location.LocationProvider
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.Address
import com.wherever.mobile.feature.business.domain.AddressLookup
import com.wherever.mobile.feature.business.domain.BusinessDraft
import com.wherever.mobile.feature.business.domain.BusinessOnboardingRepository
import com.wherever.mobile.feature.business.domain.BusinessState
import com.wherever.mobile.feature.business.domain.Catalog
import com.wherever.mobile.feature.business.domain.DAYS_IN_WEEK
import com.wherever.mobile.feature.business.domain.DESCRIPTION_MAX
import com.wherever.mobile.feature.business.domain.DaySchedule
import com.wherever.mobile.feature.business.domain.DocumentType
import com.wherever.mobile.feature.business.domain.FAR_FROM_ADDRESS_METERS
import com.wherever.mobile.feature.business.domain.MAX_PHOTOS
import com.wherever.mobile.feature.business.domain.MIN_PHOTOS
import com.wherever.mobile.feature.business.domain.NAME_MAX
import com.wherever.mobile.feature.business.domain.PRICE_LEVELS
import com.wherever.mobile.feature.business.domain.PhotoType
import com.wherever.mobile.feature.business.domain.isValidBusinessName
import com.wherever.mobile.feature.business.domain.isValidClabe
import com.wherever.mobile.feature.business.domain.isValidRange
import com.wherever.mobile.feature.business.domain.metersTo
import com.wherever.mobile.feature.business.domain.replaceWith
import com.wherever.mobile.feature.business.domain.searchable
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.PhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pasos visibles: 43_NegRegistro, 44_NegUbic, 45_NegOper, 46_NegVerif y 47_NegListo. 42 se salta con sesión. */
enum class OnboardingStep { REGISTER, LOCATION, OPERATION, VERIFY, DONE }

private const val STEP_OPERATION_DONE = 5
private const val STEP_LOCATION_DONE = 2

/** Un faltante del 422: el mensaje de la API y, si es de la dirección, la etiqueta de su campo (D-96b). */
data class MissingItem(val message: String, @StringRes val field: Int? = null)

/** `campo` de la API → etiqueta en 44_NegUbic. `calle` y `numero` van en «Calle y número». */
private val ADDRESS_FIELDS = mapOf(
    "calle" to R.string.business_street_label,
    "numero" to R.string.business_street_label,
    "colonia" to R.string.business_neighborhood_label,
    "municipio" to R.string.business_city_label,
    "estado_republica" to R.string.business_state_label,
    "cp" to R.string.business_zip_label
)

/** Horario inicial: lunes a sábado de 9 a 20, domingo cerrado. Solo es el punto de partida del formulario. */
private fun defaultWeek() = (0 until DAYS_IN_WEEK).map { day ->
    if (day == 0) DaySchedule(day) else DaySchedule(day, "09:00", "20:00", closed = false)
}

data class OnboardingUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val step: OnboardingStep = OnboardingStep.REGISTER,
    val catalog: Catalog? = null,
    val draft: BusinessDraft? = null,
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val aiWords: String = "",
    val address: Address = Address(),
    val point: GeoPoint? = null,
    val locating: Boolean = false,
    /** La ubicación guardada no es de GPS o tiene radio mayor a 100 m: se avisa, no se bloquea (nv-98, D-98d). */
    val approximate: Boolean = false,
    /** La ubicación quedó a más de 1 km de la dirección que estaba escrita (nv-98, D-98g). */
    val farFromAddress: Boolean = false,
    val schedules: List<DaySchedule> = defaultWeek(),
    val priceLevel: Int = 0,
    val averagePrice: String = "",
    val services: Set<String> = emptySet(),
    val uploadingPhoto: Boolean = false,
    /** La casilla de consentimiento para INE, comprobante y CLABE; local hasta el primer documento (nv-99, D-99b). */
    val dataConsent: Boolean = false,
    /** El consentimiento ya se registró en la API en esta sesión: la API no deja retirarlo. */
    val consentSent: Boolean = false,
    val savingConsent: Boolean = false,
    val uploadedDocuments: Set<DocumentType> = emptySet(),
    val uploadingDocument: DocumentType? = null,
    val clabe: String = "",
    val holder: String = "",
    /** Lo que falta según el 422 del alta, con el campo de la pantalla cuando es de la dirección (nv-96). */
    val missing: List<MissingItem> = emptyList(),
    val saving: Boolean = false,
    val error: UiText? = null,
    val message: UiText? = null
) {
    val photoCount: Int get() = draft?.photos?.size ?: 0

    val documentsReady: Boolean
        get() = (
            draft?.hasIne == true ||
                (DocumentType.INE_FRONT in uploadedDocuments && DocumentType.INE_BACK in uploadedDocuments)
            ) &&
            (draft?.hasProofOfAddress == true || DocumentType.PROOF_OF_ADDRESS in uploadedDocuments)

    /** Consentimiento ya registrado en la API: en esta sesión o porque el negocio ya tiene documentos. */
    val consentLocked: Boolean
        get() = consentSent ||
            uploadedDocuments.isNotEmpty() ||
            draft?.hasIne == true ||
            draft?.hasProofOfAddress == true

    val hasDataConsent: Boolean get() = dataConsent || consentLocked

    val clabeValid: Boolean get() = clabe.isEmpty() || isValidClabe(clabe)

    /** El botón principal de cada paso se habilita solo con el paso válido. */
    val canContinue: Boolean
        get() = !saving &&
            when (step) {
                OnboardingStep.REGISTER ->
                    draft != null ||
                        (isValidBusinessName(name) && category.isNotBlank() && description.length <= DESCRIPTION_MAX)
                OnboardingStep.LOCATION -> address.complete && point != null
                OnboardingStep.OPERATION ->
                    priceLevel in 1..PRICE_LEVELS &&
                        (averagePrice.toIntOrNull() ?: 0) > 0 &&
                        schedules.any { !it.closed } &&
                        schedules.all { it.closed || it.isValidRange() }
                OnboardingStep.VERIFY ->
                    photoCount >= MIN_PHOTOS &&
                        documentsReady &&
                        clabeValid &&
                        (clabe.isEmpty() || holder.isNotBlank())
                OnboardingStep.DONE -> false
            }
}

/** Alta del negocio, pasos 2 a 6 de la API y la publicación (specs/nv-34, nv-99). */
@Suppress("TooManyFunctions") // Un evento por control de los cinco pasos del alta.
@HiltViewModel
class BusinessOnboardingViewModel @Inject constructor(
    private val repository: BusinessOnboardingRepository,
    private val photos: PhotoRepository,
    private val location: LocationProvider,
    private val addresses: AddressLookup
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()
    private val exitChannel = Channel<Unit>(Channel.BUFFERED)

    /** Guardar y salir: lo guardado vive en la API (`paso_alta`) y se retoma al volver. */
    val exit: Flow<Unit> = exitChannel.receiveAsFlow()

    init {
        load()
    }

    /** Retoma el alta abierta en el paso que sigue a `paso_alta`. */
    fun load() {
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val catalog = async { repository.catalog() }
            val mine = repository.mine()
            val categories = catalog.await()
            when {
                categories is Result.Failure -> mutableState.update {
                    it.copy(loading = false, loadError = categories.error.toUiText())
                }
                mine is Result.Failure -> mutableState.update {
                    it.copy(loading = false, loadError = mine.error.toUiText())
                }
                else -> {
                    // Aprobado o pausado ya no es un alta: retomarlo daría 409 `alta_cerrada` (nv-59).
                    val open = (mine as Result.Success).data
                        .firstOrNull { it.state.editable || it.state == BusinessState.IN_REVIEW }
                    mutableState.update {
                        val base = it.copy(loading = false, catalog = (categories as Result.Success).data)
                        if (open == null) base else base.resume(open)
                    }
                }
            }
        }
    }

    // --- 43_NegRegistro ---

    fun onName(value: String) = mutableState.update { it.copy(name = value.take(NAME_MAX), error = null) }

    fun onCategory(id: String) = mutableState.update { it.copy(category = id, error = null) }

    fun onDescription(value: String) = mutableState.update { it.copy(description = value.take(DESCRIPTION_MAX)) }

    fun onAiWords(value: String) = mutableState.update { it.copy(aiWords = value) }

    /** «Que la IA me ayude» (3 palabras); solo con el borrador ya creado. */
    fun suggestDescription() {
        val draft = state.value.draft ?: return
        val words = state.value.aiWords.split(',', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (words.size != AI_WORDS) {
            mutableState.update { it.copy(error = UiText.Res(R.string.business_ai_words_hint)) }
            return
        }
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.suggestDescription(draft, words)) {
                is Result.Success -> mutableState.update {
                    it.copy(saving = false, description = result.data.take(DESCRIPTION_MAX))
                }
                is Result.Failure -> fail(result.error)
            }
        }
    }

    // --- 44_NegUbic ---

    fun onAddress(address: Address) =
        mutableState.update { it.copy(address = address, farFromAddress = false, error = null) }

    /**
     * «Estoy en mi negocio»: una posición nueva del teléfono (permisos pedidos en contexto por la pantalla). Se
     * compara con la dirección escrita y, si el `Geocoder` reconoce el punto, la dirección se reemplaza
     * (specs/nv-98, D-98b, D-98f y D-98g).
     */
    fun locate() {
        mutableState.update { it.copy(locating = true, error = null) }
        viewModelScope.launch {
            val fix = location.freshFix()
            if (fix == null) {
                mutableState.update {
                    it.copy(locating = false, error = UiText.Res(R.string.business_location_unavailable))
                }
                return@launch
            }
            val typed = state.value.address
            val far = typed.searchable &&
                (addresses.pointOf(typed)?.let { it.metersTo(fix.point) > FAR_FROM_ADDRESS_METERS } ?: false)
            val found = addresses.addressAt(fix.point)
            mutableState.update {
                it.copy(
                    locating = false,
                    point = fix.point,
                    approximate = !fix.isPrecise,
                    farFromAddress = far,
                    address = if (found == null) it.address else it.address.replaceWith(found)
                )
            }
        }
    }

    // --- 45_NegOper ---

    fun onSchedule(schedule: DaySchedule) = mutableState.update { state ->
        state.copy(schedules = state.schedules.map { if (it.day == schedule.day) schedule else it })
    }

    fun onPriceLevel(level: Int) = mutableState.update { it.copy(priceLevel = level) }

    fun onAveragePrice(value: String) = mutableState.update {
        it.copy(averagePrice = value.filter(Char::isDigit).take(PRICE_DIGITS))
    }

    fun onToggleService(id: String) = mutableState.update {
        it.copy(services = if (id in it.services) it.services - id else it.services + id)
    }

    // --- 46_NegVerif ---

    fun onPhotoPicked(source: String) {
        val draft = state.value.draft ?: return
        if (state.value.uploadingPhoto || state.value.photoCount >= MAX_PHOTOS) return
        mutableState.update { it.copy(uploadingPhoto = true, error = null) }
        viewModelScope.launch {
            val uploaded = photos.upload(source)
            val result = when {
                uploaded is Result.Failure -> uploaded
                (uploaded as Result.Success).data.state != ImageState.PUBLISHED ->
                    Result.Failure(AppError.Validation(apiMessage = null))
                else -> repository.addPhoto(
                    draft,
                    uploaded.data.id,
                    if (state.value.photoCount ==
                        0
                    ) {
                        PhotoType.FACADE
                    } else {
                        PhotoType.INTERIOR
                    }
                )
            }
            when (result) {
                is Result.Success -> mutableState.update { it.copy(uploadingPhoto = false, draft = result.data) }
                is Result.Failure -> mutableState.update {
                    it.copy(uploadingPhoto = false, error = UiText.Res(R.string.business_photo_failed))
                }
            }
        }
    }

    /**
     * La casilla es local mientras no se suba ningún documento (nv-99, D-99b): se marca y desmarca sin llamar a la API.
     * Ya registrado el consentimiento no se desmarca: la API no permite retirarlo.
     */
    fun onDataConsent(checked: Boolean) {
        if (state.value.consentLocked) return
        mutableState.update { it.copy(dataConsent = checked, error = null) }
    }

    /** El primer documento registra antes el consentimiento `datos_negocio`; sin él, la API responde 422. */
    fun onDocumentPicked(type: DocumentType, source: String) {
        val draft = state.value.draft ?: return
        if (state.value.uploadingDocument != null || !state.value.hasDataConsent) return
        val needsConsent = !state.value.consentLocked
        mutableState.update { it.copy(uploadingDocument = type, savingConsent = needsConsent, error = null) }
        viewModelScope.launch {
            if (needsConsent) {
                val consent = repository.acceptBusinessDataConsent()
                if (consent is Result.Failure) {
                    mutableState.update {
                        it.copy(uploadingDocument = null, savingConsent = false, error = consent.error.toUiText())
                    }
                    return@launch
                }
                mutableState.update { it.copy(savingConsent = false, consentSent = true) }
            }
            when (val result = repository.uploadDocument(draft, type, source)) {
                is Result.Success -> mutableState.update {
                    it.copy(uploadingDocument = null, uploadedDocuments = it.uploadedDocuments + type)
                }
                is Result.Failure -> mutableState.update {
                    it.copy(
                        uploadingDocument = null,
                        error = if (result.error is AppError.Validation && result.error.apiMessage == null) {
                            UiText.Res(R.string.business_document_invalid)
                        } else {
                            result.error.toUiText()
                        }
                    )
                }
            }
        }
    }

    fun onClabe(value: String) = mutableState.update { it.copy(clabe = value.filter(Char::isDigit).take(CLABE_DIGITS)) }

    fun onHolder(value: String) = mutableState.update { it.copy(holder = value) }

    // --- Avance ---

    /** Botón principal de cada paso. */
    fun next() {
        val current = state.value
        if (!current.canContinue) return
        mutableState.update { it.copy(saving = true, error = null, missing = emptyList()) }
        viewModelScope.launch {
            when (current.step) {
                OnboardingStep.REGISTER -> register(current)
                OnboardingStep.LOCATION -> save(OnboardingStep.OPERATION) {
                    repository.saveLocation(it, current.address, checkNotNull(current.point))
                }
                OnboardingStep.OPERATION -> save(OnboardingStep.VERIFY) { draft ->
                    when (val schedules = repository.saveSchedules(draft, current.schedules)) {
                        is Result.Failure -> schedules
                        is Result.Success -> repository.saveOperation(
                            schedules.data,
                            current.priceLevel,
                            current.averagePrice.toInt(),
                            current.services.toList()
                        )
                    }
                }
                OnboardingStep.VERIFY -> publish(current)
                OnboardingStep.DONE -> Unit
            }
        }
    }

    fun back() {
        val previous = when (state.value.step) {
            OnboardingStep.REGISTER, OnboardingStep.DONE -> null
            OnboardingStep.LOCATION -> OnboardingStep.REGISTER
            OnboardingStep.OPERATION -> OnboardingStep.LOCATION
            OnboardingStep.VERIFY -> OnboardingStep.OPERATION
        }
        if (previous == null) {
            exitChannel.trySend(Unit)
        } else {
            mutableState.update { it.copy(step = previous, error = null) }
        }
    }

    fun saveAndExit() {
        exitChannel.trySend(Unit)
    }

    /** «Editar mi solicitud» (rechazada): vuelve al primer paso que falta. */
    fun edit() = mutableState.update { state ->
        state.draft?.let { state.resume(it.copy(state = BusinessState.DRAFT)) }
            ?: state
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private suspend fun register(current: OnboardingUiState) {
        val existing = current.draft
        if (existing != null) {
            // Ya creado: si la renovación falló antes, «Continuar» la reintenta sin crear otro negocio (nv-100).
            activate(existing)
            return
        }
        when (val result = repository.create(current.name, current.category, current.description)) {
            is Result.Success -> {
                mutableState.update { it.copy(draft = result.data) }
                activate(result.data)
            }
            is Result.Failure -> fail(result.error)
        }
    }

    /**
     * Con el primer negocio el backend agrega el rol `comerciante` y pide renovar antes del paso 2
     * (`requiere_refresh`); con el token viejo, `alta/2` responde 403 (specs/nv-100, D-100b).
     */
    private suspend fun activate(draft: BusinessDraft) {
        if (!draft.requiresRefresh) {
            mutableState.update { it.copy(saving = false, step = OnboardingStep.LOCATION) }
            return
        }
        when (repository.activateMerchant()) {
            is Result.Success -> mutableState.update {
                it.copy(saving = false, draft = draft.copy(requiresRefresh = false), step = OnboardingStep.LOCATION)
            }
            is Result.Failure -> mutableState.update {
                it.copy(saving = false, error = UiText.Res(R.string.business_activate_failed))
            }
        }
    }

    private suspend fun save(next: OnboardingStep, block: suspend (BusinessDraft) -> Result<BusinessDraft>) {
        val draft = state.value.draft ?: return
        when (val result = block(draft)) {
            is Result.Success -> mutableState.update { it.copy(saving = false, draft = result.data, step = next) }
            is Result.Failure -> fail(result.error)
        }
    }

    /** Paso 4 (fotos), paso 6 (documentos), CLABE si se escribió y publicar (nv-99, D-99a). */
    private suspend fun publish(current: OnboardingUiState) {
        var draft = current.draft ?: return
        for (step in listOf(repository::confirmPhotos, repository::confirmDocuments)) {
            when (val result = step(draft)) {
                is Result.Success -> draft = result.data
                is Result.Failure -> return fail(result.error)
            }
        }
        if (current.clabe.isNotEmpty()) {
            val saved = repository.saveDepositAccount(draft, current.clabe, current.holder)
            if (saved is Result.Failure) return fail(saved.error)
        }
        when (val result = repository.publish(draft)) {
            is Result.Success -> mutableState.update {
                it.copy(saving = false, draft = result.data, step = OnboardingStep.DONE)
            }
            is Result.Failure -> fail(result.error, draft)
        }
    }

    /** 422 de publicar: la lista de faltantes tal cual. 409 (otra versión o `alta_cerrada`): se recarga. */
    private fun fail(error: AppError, draft: BusinessDraft? = null) {
        val missing = (error as? AppError.Validation)?.fields.orEmpty().map {
            MissingItem(it.message, ADDRESS_FIELDS[it.field])
        }
        mutableState.update {
            it.copy(
                saving = false,
                draft = draft ?: it.draft,
                missing = missing,
                error = if (error is AppError.Conflict) UiText.Res(R.string.business_conflict) else error.toUiText()
            )
        }
        if (error is AppError.Conflict) load()
    }

    private companion object {
        const val AI_WORDS = 3
        const val PRICE_DIGITS = 6
        const val CLABE_DIGITS = 18
    }
}

/** Siguiente paso según `paso_alta` y el estado del alta. */
private fun OnboardingUiState.resume(draft: BusinessDraft): OnboardingUiState {
    val step = when {
        draft.state == BusinessState.IN_REVIEW -> OnboardingStep.DONE
        draft.step < STEP_LOCATION_DONE -> OnboardingStep.LOCATION
        draft.step < STEP_OPERATION_DONE -> OnboardingStep.OPERATION
        else -> OnboardingStep.VERIFY
    }
    return copy(
        draft = draft,
        step = step,
        name = draft.name,
        category = draft.category,
        description = draft.description,
        address = if (draft.address.complete) draft.address else address,
        schedules = if (draft.schedules.isNotEmpty()) draft.schedules else schedules,
        priceLevel = if (draft.priceLevel > 0) draft.priceLevel else priceLevel,
        averagePrice = if (draft.averagePrice > 0) draft.averagePrice.toString() else averagePrice,
        services = if (draft.services.isNotEmpty()) draft.services.toSet() else services
    )
}
