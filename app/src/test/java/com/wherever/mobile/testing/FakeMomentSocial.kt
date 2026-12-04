package com.wherever.mobile.testing

import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.feed.domain.Comment
import com.wherever.mobile.feature.feed.domain.CommentAuthor
import com.wherever.mobile.feature.feed.domain.CommentState
import com.wherever.mobile.feature.feed.domain.MomentSocialRepository
import com.wherever.mobile.feature.feed.domain.ReactionPerson
import com.wherever.mobile.feature.feed.domain.ReactionTab
import com.wherever.mobile.feature.feed.domain.Reactions
import com.wherever.mobile.feature.feed.domain.SocialTarget
import com.wherever.mobile.feature.feed.domain.StoryPerson

fun comment(id: String, parent: String? = null, state: CommentState = CommentState.PUBLISHED, own: Boolean = false) =
    Comment(
        id,
        CommentAuthor("u$id", "Persona $id", null, null),
        parent,
        "texto $id",
        state,
        own,
        own,
        "2026-11-23T10:00:00Z"
    )

class FakeMomentSocial : MomentSocialRepository {
    var likeResult: Result<Unit> = Result.Success(Unit)
    var reactions =
        Reactions(1, 1, 0, listOf(ReactionPerson("yo", "Prueba", null, null, "yo", 0, liked = true, going = false)))
    var commentsResult: Result<PageResult<Comment>> = Result.Success(PageResult(listOf(comment("c1")), null))
    var addResult: Result<Comment>? = null
    var stories: List<StoryPerson> = emptyList()
    val calls = mutableListOf<String>()

    override suspend fun setLiked(id: String, liked: Boolean, target: SocialTarget): Result<Unit> {
        calls += "${target.prefix()}like:$liked"
        return likeResult
    }

    override suspend fun reactions(id: String, tab: ReactionTab, target: SocialTarget): Result<Reactions> {
        calls += "${target.prefix()}reactions:${tab.apiValue}"
        return Result.Success(reactions)
    }

    override suspend fun comments(id: String, cursor: String?, target: SocialTarget): Result<PageResult<Comment>> {
        calls += "${target.prefix()}comments:$id"
        return commentsResult
    }

    override suspend fun addComment(
        id: String,
        text: String,
        parentId: String?,
        target: SocialTarget
    ): Result<Comment> {
        calls += "${target.prefix()}add:$text:$parentId"
        return addResult ?: Result.Success(comment("new", parentId, own = true).copy(text = text))
    }

    override suspend fun deleteComment(commentId: String): Result<Unit> {
        calls += "delete:$commentId"
        return Result.Success(Unit)
    }

    override suspend fun stories(): Result<List<StoryPerson>> = Result.Success(stories)
}

/** Las llamadas de planes llevan `plan:` delante; las de momentos, nada (como antes de nv-74). */
private fun SocialTarget.prefix(): String = if (this == SocialTarget.PLAN) "plan:" else ""
