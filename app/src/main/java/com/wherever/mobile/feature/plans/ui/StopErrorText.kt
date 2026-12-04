package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText

/** «Parada 6b04…: cerrado» o «parada 2: no_cabe» (backend `planes/recalculo.go`). */
private val STOP_ERROR = Regex("""[Pp]arada\s+([0-9a-f]{24}|\d+)\s*:\s*([a-z_]+)""")

/**
 * El backend explica por qué una parada no sirve con su id (o su número) y un código. Se traduce al nombre
 * del lugar y a una frase; si no se reconoce, queda el mensaje normal. Encontrado al probar con staging:
 * la app mostraba «Parada 6b045db57d777f3ea0301d45: cerrado».
 *
 * Al crear un plan (`POST /planes`) el id es el de la parada recién creada, que la app no conoce: con una
 * sola parada se usa su nombre y con varias, la frase sin nombre (prueba en teléfono, 2026-12-04).
 */
internal fun AppError.stopErrorText(stopNames: List<Pair<String, String>>): UiText {
    val match = apiMessage?.let(STOP_ERROR::find)
    val ref = match?.groupValues?.get(1)
    val name = ref?.let { r ->
        stopNames.firstOrNull { it.first == r }?.second
            ?: r.toIntOrNull()?.let { stopNames.getOrNull(it)?.second ?: stopNames.getOrNull(it - 1)?.second }
            ?: stopNames.singleOrNull()?.second
    }
    val texts = STOP_TEXTS[match?.groupValues?.get(2)]
    return when {
        texts == null -> toUiText()
        name != null -> UiText.Res(texts.first, listOf(name))
        else -> UiText.Res(texts.second)
    }
}

/** Código del backend → (frase con el nombre del lugar, frase sin nombre). */
private val STOP_TEXTS = mapOf(
    "cerrado" to (R.string.plan_stop_closed to R.string.plan_stop_closed_any),
    "no_cabe" to (R.string.plan_stop_overlap to R.string.plan_stop_overlap_any),
    "duracion" to (R.string.plan_stop_duration to R.string.plan_stop_duration_any),
    "precio" to (R.string.plan_stop_price to R.string.plan_stop_price_any),
    "negocio_no_disponible" to (R.string.plan_stop_unavailable to R.string.plan_stop_unavailable_any)
)
