package com.wherever.mobile.feature.vaca.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.vaca.domain.Debt
import com.wherever.mobile.feature.vaca.domain.DebtStatus
import com.wherever.mobile.feature.vaca.domain.Expense
import com.wherever.mobile.feature.vaca.domain.ExpenseConcept
import com.wherever.mobile.feature.vaca.domain.MyDebt
import com.wherever.mobile.feature.vaca.domain.MyDebts
import com.wherever.mobile.feature.vaca.domain.NewExpense
import com.wherever.mobile.feature.vaca.domain.PersonBalance
import com.wherever.mobile.feature.vaca.domain.SplitMode
import com.wherever.mobile.feature.vaca.domain.VacaRepository
import com.wherever.mobile.feature.vaca.domain.VacaSummary
import javax.inject.Inject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Gastos que se muestran en «Quién pagó» (la API pagina de 50 en 50 como máximo). */
private const val EXPENSES_LIMIT = 50

/** La vaca contra la API real (specs/nv-26 y nv-82). No guarda nada en el teléfono: la API recalcula el corte. */
class VacaRepositoryImpl @Inject constructor(private val api: VacaApi) : VacaRepository {
    override suspend fun summary(groupId: String): Result<VacaSummary> = safeApiCall {
        val vaca = api.vaca(groupId)
        val expenses = api.expenses(groupId, EXPENSES_LIMIT)
        VacaSummary(
            totalCents = vaca.total,
            people = vaca.people.map { PersonBalance(it.userId, it.name, it.put, it.share, it.balance) },
            debts = vaca.debts.map {
                Debt(
                    id = it.id,
                    debtorId = it.debtor.userId(),
                    creditorId = it.creditor.userId(),
                    amountCents = it.amount,
                    status = it.status.toDebtStatus()
                )
            },
            expenses = expenses.items.map { it.toExpense() }
        )
    }

    override suspend fun addExpense(groupId: String, expense: NewExpense): Result<Unit> = safeApiCall {
        api.addExpense(
            groupId,
            NewExpenseDto(
                amount = expense.amountCents,
                concept = expense.concept.apiValue,
                description = expense.description.trim().takeIf { it.isNotEmpty() },
                paidBy = expense.paidBy,
                splitBetween = expense.splitBetween,
                mode = expense.mode.apiValue,
                custom = expense.customAmounts(),
                planId = expense.planId,
                clientId = expense.clientId
            )
        )
    }

    override suspend fun markPaid(debtId: String): Result<Unit> =
        safeApiCall { api.payDebt(debtId, PayDebtDto("pagada")) }

    override suspend fun myDebts(paid: Boolean): Result<MyDebts> = safeApiCall {
        val dto = api.myDebts(if (paid) "pagada" else "pendiente")
        MyDebts(
            owe = dto.owe.map { it.toMyDebt(other = it.creditor) },
            owedToMe = dto.owedToMe.map { it.toMyDebt(other = it.debtor) },
            totalOweCents = dto.totalOwe,
            totalOwedCents = dto.totalOwed
        )
    }

    override suspend fun updateExpense(expense: Expense, changes: NewExpense, confirm: Boolean): Result<Unit> =
        safeApiCall {
            api.updateExpense(
                expense.id,
                expense.ifMatch(),
                ExpensePatchDto(
                    amount = changes.amountCents,
                    concept = changes.concept.apiValue,
                    // Vacía borra la descripción: en PATCH un campo ausente no cambia.
                    description = changes.description.trim(),
                    paidBy = changes.paidBy,
                    splitBetween = changes.splitBetween,
                    mode = changes.mode.apiValue,
                    custom = changes.customAmounts(),
                    confirm = confirm
                )
            )
        }

    override suspend fun deleteExpense(expense: Expense, confirm: Boolean): Result<Unit> =
        safeApiCall { api.deleteExpense(expense.id, expense.ifMatch(), confirm) }
}

private fun Expense.ifMatch(): String = "\"$version\""

private fun NewExpense.customAmounts(): List<CustomAmountDto>? = if (mode == SplitMode.CUSTOM) {
    splitBetween.map { CustomAmountDto(it, customCents[it] ?: 0) }
} else {
    null
}

private fun String.toDebtStatus(): DebtStatus = if (this == "pagada") DebtStatus.PAID else DebtStatus.PENDING

private fun ExpenseDto.toExpense(): Expense = Expense(
    id = id,
    amountCents = amount,
    concept = ExpenseConcept.from(concept),
    description = description?.takeIf { d -> d.isNotBlank() },
    paidBy = paidBy?.userId().orEmpty(),
    splitBetween = splitBetween.orEmpty(),
    mode = SplitMode.entries.firstOrNull { m -> m.apiValue == mode } ?: SplitMode.EQUAL,
    customCents = custom.orEmpty().associate { c -> c.userId to c.amount },
    createdBy = createdBy,
    version = version
)

private fun DebtDto.toMyDebt(other: JsonElement): MyDebt = MyDebt(
    id = id,
    groupId = groupId,
    otherName = other.userName(),
    amountCents = amount,
    status = status.toDebtStatus()
)

/** Nombre de `{usuario_id, nombre}`; vacío si llegó solo el id. */
private fun JsonElement.userName(): String =
    (this as? JsonObject)?.get("nombre")?.jsonPrimitive?.contentOrNull.orEmpty()

/** Id de un usuario que llega como texto o como objeto `{id}` / `{usuario_id}`. */
private fun JsonElement.userId(): String = when (this) {
    is JsonPrimitive -> contentOrNull.orEmpty()
    is JsonObject -> (this["id"] ?: this["usuario_id"])?.jsonPrimitive?.contentOrNull.orEmpty()
    else -> ""
}
