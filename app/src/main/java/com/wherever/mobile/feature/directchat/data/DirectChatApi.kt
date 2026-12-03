package com.wherever.mobile.feature.directchat.data

import com.wherever.mobile.feature.groups.data.ReactionDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class OpenConversationDto(@SerialName("usuario_id") val userId: String)

@Serializable
data class DirectPersonDto(
    /** Sin `id` ni foto si la otra cuenta se borró: `nombre` es «Usuario de Wherever» (backend nv-104). */
    @SerialName("id") val id: String? = null,
    @SerialName("nombre") val name: String = "",
    @SerialName("foto_url") val photoUrl: String? = null
)

@Serializable
data class LastMessageDto(
    @SerialName("texto") val text: String = "",
    @SerialName("autor_id") val authorId: String? = null,
    @SerialName("eliminado") val deleted: Boolean = false,
    @SerialName("creado_en") val createdAt: String
)

@Serializable
data class ConversationDto(
    @SerialName("id") val id: String,
    @SerialName("otro") val other: DirectPersonDto? = null,
    @SerialName("ultimo_mensaje") val lastMessage: LastMessageDto? = null,
    @SerialName("no_leidos") val unread: Int = 0
)

@Serializable
data class ConversationListDto(@SerialName("items") val items: List<ConversationDto> = emptyList())

@Serializable
data class AttachmentDto(
    @SerialName("tipo") val kind: String,
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String? = null,
    @SerialName("invitacion") val invite: String? = null
)

@Serializable
data class DirectMessageDto(
    @SerialName("id") val id: String,
    @SerialName("autor_id") val authorId: String? = null,
    @SerialName("texto") val text: String = "",
    @SerialName("adjunto") val attachment: AttachmentDto? = null,
    @SerialName("eliminado") val deleted: Boolean = false,
    @SerialName("creado_en") val createdAt: String,
    @SerialName("reacciones") val reactions: List<ReactionDto> = emptyList()
)

@Serializable
data class DirectMessagePageDto(
    @SerialName("items") val items: List<DirectMessageDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

@Serializable
data class AttachmentRequestDto(@SerialName("tipo") val kind: String, @SerialName("id") val id: String)

@Serializable
data class DirectSendDto(
    @SerialName("texto") val text: String,
    @SerialName("id_cliente") val clientId: String,
    @SerialName("adjunto") val attachment: AttachmentRequestDto? = null
)

/** wherever-backend nv-87: mensajes directos entre amigos. */
interface DirectChatApi {
    /** Las que tienen al menos un mensaje, la más reciente primero (specs/nv-93). */
    @GET("conversaciones")
    suspend fun list(): ConversationListDto

    @POST("conversaciones")
    suspend fun open(@Body body: OpenConversationDto): ConversationDto

    @GET("conversaciones/{id}/mensajes")
    suspend fun messages(
        @Path("id") id: String,
        @Query("cursor") cursor: String? = null,
        @Query("despues_de") after: String? = null,
        @Query("limite") limit: Int = PAGE_SIZE
    ): DirectMessagePageDto

    @POST("conversaciones/{id}/mensajes")
    suspend fun send(@Path("id") id: String, @Body body: DirectSendDto): DirectMessageDto

    @PUT("conversaciones/{id}/mensajes/{mid}/reacciones")
    suspend fun react(@Path("id") id: String, @Path("mid") messageId: String, @Body body: JsonObject): DirectMessageDto

    @DELETE("conversaciones/{id}/mensajes/{mid}")
    suspend fun deleteMessage(@Path("id") id: String, @Path("mid") messageId: String)

    @POST("conversaciones/{id}/leido")
    suspend fun markRead(@Path("id") id: String)

    companion object {
        const val PAGE_SIZE = 30
    }
}
