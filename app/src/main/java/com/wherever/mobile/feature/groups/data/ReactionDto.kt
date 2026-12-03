package com.wherever.mobile.feature.groups.data

import com.wherever.mobile.feature.groups.domain.Reaction
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class ReactionDto(
    @SerialName("emoji") val emoji: String,
    @SerialName("total") val total: Int = 0,
    @SerialName("mia") val mine: Boolean = false
)

/** `null` quita mi reacción: el campo va siempre, aunque `ApiJson` omita los nulos (`explicitNulls = false`). */
fun reactionBody(emoji: String?): JsonObject = buildJsonObject { put("emoji", emoji) }

fun ReactionDto.toDomain() = Reaction(emoji, total, mine)
