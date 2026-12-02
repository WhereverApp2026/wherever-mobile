package com.wherever.mobile.feature.groups.domain

/** Reacción a un mensaje, del grupo o directo: una por persona (backend nv-57 y nv-87). */
data class Reaction(val emoji: String, val total: Int, val mine: Boolean)

/** Lista fija de la API: otro emoji da 422. */
val REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "😢", "🎉")
