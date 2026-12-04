package com.wherever.mobile.testing

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.feed.domain.FeedRepository
import com.wherever.mobile.feature.feed.domain.FriendPlanAuthor
import com.wherever.mobile.feature.feed.domain.FriendPlanPage
import com.wherever.mobile.feature.feed.domain.FriendPlanPost
import com.wherever.mobile.feature.feed.domain.FriendPlanStop
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.feed.domain.MomentPage

/** Feed de amigos de nv-17 en memoria: momentos, planes de amigos y Me apunto. */
class FakeFeedRepository : FeedRepository {
    val pages = mutableMapOf<String?, Result<MomentPage>>()
    var momentResult: Result<Moment> = Result.Failure(AppError.NotFound())
    var plansResult: Result<FriendPlanPage> = Result.Success(FriendPlanPage(emptyList(), null))
    var joinResult: Result<Unit> = Result.Success(Unit)
    var leaveResult: Result<Unit> = Result.Success(Unit)
    var updateResult: Result<Moment>? = null
    var deleteResult: Result<Unit> = Result.Success(Unit)
    val calls = mutableListOf<String>()

    override suspend fun feed(cursor: String?): Result<MomentPage> {
        calls += "feed:$cursor"
        return pages[cursor] ?: Result.Success(MomentPage(emptyList(), null))
    }

    override suspend fun moment(id: String): Result<Moment> {
        calls += "moment:$id"
        return momentResult
    }

    override suspend fun friendPlans(cursor: String?): Result<FriendPlanPage> {
        calls += "plans:$cursor"
        return plansResult
    }

    override suspend fun joinPlan(planId: String): Result<Unit> {
        calls += "join:$planId"
        return joinResult
    }

    override suspend fun leavePlan(planId: String): Result<Unit> {
        calls += "leave:$planId"
        return leaveResult
    }

    override suspend fun updateMomentText(moment: Moment, text: String): Result<Moment> {
        calls += "update:${moment.id}:v${moment.version}:$text"
        return updateResult ?: Result.Success(moment.copy(text = text, momentText = text, version = moment.version + 1))
    }

    override suspend fun deleteMoment(moment: Moment): Result<Unit> {
        calls += "delete:${moment.id}:v${moment.version}"
        return deleteResult
    }
}

/** Plan «Domingo de jardín» de QA B con una parada sin nombre (la API a veces lo manda vacío). */
fun sampleFriendPlan(id: String = "pl1", joined: Boolean = false) = FriendPlanPost(
    id = id,
    name = "Domingo de jardín",
    date = "2026-12-07T06:00:00Z",
    author = FriendPlanAuthor("u1", "QA B", "qa_b", null),
    stops = listOf(
        FriendPlanStop("2026-12-07T16:00:00Z", "p1", null),
        FriendPlanStop("2026-12-07T19:00:00Z", "p2", "Jardín del Cerro")
    ),
    costPerPerson = 320,
    joinedTotal = 1,
    joinedFriends = emptyList(),
    likes = 0,
    comments = 0,
    joinedByMe = joined
)
