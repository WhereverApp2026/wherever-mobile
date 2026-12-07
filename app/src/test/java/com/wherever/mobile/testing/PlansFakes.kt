package com.wherever.mobile.testing

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.feature.plans.domain.ManualPlan
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanAssistantRepository
import com.wherever.mobile.feature.plans.domain.PlanBooking
import com.wherever.mobile.feature.plans.domain.PlanBookingRepository
import com.wherever.mobile.feature.plans.domain.PlanDraft
import com.wherever.mobile.feature.plans.domain.PlanRequest
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.PlanSummary
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.PlansTab
import com.wherever.mobile.feature.plans.domain.PopularPlan
import com.wherever.mobile.feature.plans.domain.ShareLink
import com.wherever.mobile.feature.plans.domain.StopBooking
import com.wherever.mobile.feature.plans.domain.StopBookingStatus
import com.wherever.mobile.feature.plans.domain.StopReservation

fun sampleStop(id: String, placeId: String, arrives: String) =
    PlanStop(id, placeId, "Lugar $placeId", "cafeteria", arrives, minutes = 60, price = 150)

fun sampleDraft(source: String = "ia") = PlanDraft(
    name = "Tarde de café",
    date = "2026-11-18",
    people = 2,
    budget = 600,
    mobility = Mobility.WALK,
    stops = listOf(sampleStop("s1", "n1", "2026-11-18T22:00:00Z"), sampleStop("s2", "n2", "2026-11-18T23:15:00Z")),
    transfers = emptyList(),
    totalCost = 600,
    costPerPerson = 300,
    source = source,
    notice = null,
    parameters = null
)

fun samplePlan(version: Int = 1) = Plan(
    id = "plan1",
    name = "Tarde de café",
    date = "2026-11-18",
    people = 2,
    budget = 600,
    mobility = Mobility.WALK,
    stops = listOf(
        sampleStop("s1", "n1", "2026-11-18T22:00:00Z"),
        sampleStop("s2", "n2", "2026-11-18T23:15:00Z"),
        sampleStop("s3", "n3", "2026-11-19T00:30:00Z")
    ),
    transfers = emptyList(),
    totalCost = 900,
    costPerPerson = 450,
    isPublic = false,
    version = version
)

class FakePlanAssistantRepository : PlanAssistantRepository {
    var generateResult: Result<PlanDraft> = Result.Success(sampleDraft())
    val requests = mutableListOf<PlanRequest>()
    val excluded = mutableListOf<List<String>>()

    /** Se espera antes de responder: sirve para ver los pasos de Generando y cancelar (nv-23). */
    var beforeAnswer: suspend () -> Unit = {}

    override suspend fun generate(request: PlanRequest): Result<PlanDraft> {
        requests += request
        beforeAnswer()
        return generateResult
    }

    override suspend fun otherIdea(request: PlanRequest, exclude: List<String>): Result<PlanDraft> {
        requests += request
        excluded += exclude
        return Result.Success(
            sampleDraft().copy(stops = listOf(sampleStop("s9", "n9", "2026-11-18T22:00:00Z")))
        )
    }

    override suspend fun popular(near: GeoPoint): Result<List<PopularPlan>> =
        Result.Success(listOf(PopularPlan("pop1", "Ruta de tacos", 3, 200, 12, listOf("Tacos Don Gus"))))
}

@Suppress("TooManyFunctions")
class FakePlansRepository : PlansRepository {
    var plan: Plan = samplePlan()
    var editResult: Result<Plan>? = null

    /** Si no es null, `get` lo devuelve en lugar del plan (p. ej. un error). */
    var getResult: Result<Plan>? = null
    var saveResult: Result<Plan> = Result.Success(samplePlan())
    val calls = mutableListOf<String>()
    var lastOrder: List<String> = emptyList()
    var lastArrives: String? = null
    var clonedTo: String? = null

    private fun edited(name: String): Result<Plan> {
        calls += name
        return editResult ?: Result.Success(plan.copy(version = plan.version + 1).also { plan = it })
    }

    override suspend fun save(draft: PlanDraft): Result<Plan> {
        calls += "save"
        return saveResult
    }

    override suspend fun list(tab: PlansTab): Result<List<PlanSummary>> {
        calls += "list:${tab.apiValue}"
        return Result.Success(listOf(PlanSummary("plan1", "Tarde de café", "2026-11-18", 3, 450)))
    }

    override suspend fun get(id: String): Result<Plan> {
        calls += "get"
        return getResult ?: Result.Success(plan)
    }

    override suspend fun rename(plan: Plan, name: String): Result<Plan> = edited("rename:$name")

    override suspend fun delete(plan: Plan): Result<Unit> {
        calls += "delete"
        return Result.Success(Unit)
    }

    override suspend fun clone(planId: String, date: String): Result<Plan> {
        clonedTo = date
        return Result.Success(plan.copy(id = "plan2"))
    }

    override suspend fun addStop(plan: Plan, placeId: String, arrives: String, minutes: Int): Result<Plan> {
        lastArrives = arrives
        return edited("add:$placeId")
    }

    override suspend fun reorder(plan: Plan, order: List<String>): Result<Plan> {
        lastOrder = order
        return edited("reorder")
    }

    override suspend fun moveStop(plan: Plan, stopId: String, arrives: String): Result<Plan> {
        lastArrives = arrives
        return edited("move:$stopId")
    }

    override suspend fun removeStop(plan: Plan, stopId: String): Result<Plan> = edited("remove:$stopId")

    val alternativeQueries = mutableListOf<Pair<String, String?>>()
    var created: ManualPlan? = null
    var createResult: Result<Plan>? = null

    /** Nulo: una alternativa fija (Café Nuevo). */
    var alternativesResult: Result<List<Alternative>>? = null

    override suspend fun alternatives(plan: Plan, stopId: String, query: String?): Result<List<Alternative>> {
        alternativeQueries += stopId to query
        return alternativesResult ?: Result.Success(listOf(Alternative("n7", "Café Nuevo", "cafeteria", 300.0, 4)))
    }

    override suspend fun create(plan: ManualPlan): Result<Plan> {
        calls += "create"
        created = plan
        return createResult ?: Result.Success(samplePlan().copy(id = "manual1"))
    }

    override suspend fun replaceStop(plan: Plan, stopId: String, placeId: String): Result<Plan> =
        edited("replace:$stopId:$placeId")

    var shareResult: Result<ShareLink> =
        Result.Success(ShareLink("enlace-de-prueba/plan#codigo=abc", "2026-11-25T00:00:00Z"))
    var stopSharingResult: Result<Unit> = Result.Success(Unit)

    override suspend fun share(plan: Plan): Result<ShareLink> {
        calls += "share:${plan.id}"
        return shareResult
    }

    override suspend fun stopSharing(planId: String): Result<Unit> {
        calls += "stopSharing:$planId"
        return stopSharingResult
    }
}

/** «Reservar el plan» (nv-69): guarda cada llave y responde lo que se le pida, en orden. */
class FakePlanBookingRepository : PlanBookingRepository {
    val keys = mutableListOf<String>()
    val bookResults = ArrayDeque<Result<PlanBooking>>()
    var summaryResult: Result<PlanBooking?> = Result.Success(null)

    override suspend fun book(
        planId: String,
        idempotencyKey: String,
        people: Int?,
        note: String?
    ): Result<PlanBooking> {
        keys += idempotencyKey
        return bookResults.removeFirst().also { if (it is Result.Success) summaryResult = Result.Success(it.data) }
    }

    override suspend fun summary(planId: String): Result<PlanBooking?> = summaryResult
}

/** s1 reservada, s2 apartada con anticipo de $150 y s3 sin reservas, como `samplePlan`. */
fun mixedBooking() = PlanBooking(
    stops = listOf(
        StopBooking("s1", "n1", StopBookingStatus.BOOKED, StopReservation("r1", "K7M2P9", "2026-11-18T22:00:00Z", 0)),
        StopBooking(
            "s2",
            "n2",
            StopBookingStatus.AWAITING_DEPOSIT,
            StopReservation("r2", "W6N8PG", "2026-11-18T23:00:00Z", 15_000)
        ),
        StopBooking("s3", "n3", StopBookingStatus.NOT_ACCEPTED)
    ),
    depositTotalCents = 15_000,
    toPay = 1
)

fun allBooked() = PlanBooking(
    stops = listOf("s1", "s2", "s3").mapIndexed { i, id ->
        StopBooking(id, "n${i + 1}", StopBookingStatus.BOOKED, StopReservation("r$i", "C0D1G$i", "", 0))
    },
    depositTotalCents = 0,
    toPay = 0
)
