package com.wherever.mobile.feature.vaca.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.groups.domain.Group
import com.wherever.mobile.feature.groups.domain.GroupsRepository
import com.wherever.mobile.feature.vaca.domain.MyDebts
import com.wherever.mobile.feature.vaca.domain.VacaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyDebtsUiState(
    val loading: Boolean = true,
    val error: UiText? = null,
    /** Pendientes (`false`) o pagadas (`true`). */
    val paid: Boolean = false,
    val debts: MyDebts? = null,
    /** Cada grupo por id, de la primera página de 44_MisGrupos, para poner su nombre; si falta, «Grupo». */
    val groups: Map<String, Group> = emptyMap()
) {
    val empty: Boolean
        get() = debts?.let { it.owe.isEmpty() && it.owedToMe.isEmpty() } == true
}

/** «Mis cuentas» (specs/nv-82): lo que debo y me deben en todos mis grupos. La Vaca no mueve dinero. */
@HiltViewModel
class MyDebtsViewModel @Inject constructor(private val vaca: VacaRepository, private val groups: GroupsRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(MyDebtsUiState())
    val state: StateFlow<MyDebtsUiState> = mutableState.asStateFlow()

    fun load() {
        val paid = state.value.paid
        mutableState.update { it.copy(loading = it.debts == null, error = null) }
        viewModelScope.launch {
            val names = async { groupNames() }
            val result = vaca.myDebts(paid)
            val loadedNames = names.await()
            mutableState.update {
                // Si mientras tanto cambió el filtro, esta respuesta ya no aplica.
                if (it.paid != paid) return@update it
                when (result) {
                    is Result.Success -> it.copy(
                        loading = false,
                        debts = result.data,
                        groups = it.groups + loadedNames
                    )
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }

    fun onPaid(paid: Boolean) {
        if (paid == state.value.paid) return
        mutableState.update { it.copy(paid = paid, debts = null) }
        load()
    }

    private suspend fun groupNames(): Map<String, Group> = when (val result = groups.groups()) {
        is Result.Success -> result.data.items.associateBy { it.id }
        is Result.Failure -> emptyMap()
    }
}
