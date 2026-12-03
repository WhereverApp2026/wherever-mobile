package com.wherever.mobile.testing

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.directchat.domain.Conversation
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.directchat.domain.DirectAttachment
import com.wherever.mobile.feature.directchat.domain.DirectChatRepository
import com.wherever.mobile.feature.directchat.domain.DirectMessage
import com.wherever.mobile.feature.groups.domain.MessageStatus

fun sampleDirect(id: String, author: String?, at: String, attachment: DirectAttachment? = null) =
    DirectMessage(id, null, author, "texto $id", attachment, false, at, MessageStatus.SENT)

class FakeDirectChatRepository : DirectChatRepository {
    var openResult: Result<Conversation> = Result.Success(Conversation("c1", "u2", "Mariana López", null))
    var pageResult: Result<PageResult<DirectMessage>> = Result.Success(PageResult(emptyList(), null))
    var newerResult: Result<List<DirectMessage>> = Result.Success(emptyList())
    var sendResult: ((text: String, clientId: String) -> Result<DirectMessage>)? = null
    var conversationsResult: Result<List<ConversationSummary>> = Result.Success(emptyList())
    val calls = mutableListOf<String>()

    override suspend fun conversations(): Result<List<ConversationSummary>> {
        calls += "conversations"
        return conversationsResult
    }

    override suspend fun open(userId: String): Result<Conversation> {
        calls += "open:$userId"
        return openResult
    }

    override suspend fun messages(conversationId: String, cursor: String?): Result<PageResult<DirectMessage>> {
        calls += "messages:$conversationId:${cursor.orEmpty()}"
        return pageResult
    }

    override suspend fun newer(conversationId: String, afterId: String): Result<List<DirectMessage>> {
        calls += "newer:$conversationId:$afterId"
        return newerResult
    }

    override suspend fun send(
        conversationId: String,
        text: String,
        clientId: String,
        planId: String?,
        momentId: String?
    ): Result<DirectMessage> {
        calls += "send:$conversationId:$text:${planId.orEmpty()}" + (momentId?.let { ":momento:$it" } ?: "")
        return sendResult?.invoke(text, clientId)
            ?: Result.Success(sampleDirect("s${calls.size}", "yo", "2026-11-24T18:00:00Z").copy(text = text))
    }

    var reactResult: Result<DirectMessage> = Result.Failure(AppError.NotFound())
    var deleteResult: Result<Unit> = Result.Success(Unit)

    override suspend fun react(conversationId: String, messageId: String, emoji: String?): Result<DirectMessage> {
        calls += "react:$messageId:$emoji"
        return reactResult
    }

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        calls += "delete:$messageId"
        return deleteResult
    }

    override suspend fun markRead(conversationId: String): Result<Unit> {
        calls += "read:$conversationId"
        return Result.Success(Unit)
    }
}
