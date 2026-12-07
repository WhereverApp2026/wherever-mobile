package com.wherever.mobile.feature.account.domain

/** Ladas de la hoja de teléfono de 84_DatosPers (specs/nv-80 D-80b): México primero. */
enum class DialCode(val prefix: String) {
    MX("52"),
    US("1"),
    ES("34"),
    CO("57"),
    AR("54")
}

private val SEPARATORS = Regex("[\\s\\-().]")

/** E.164: `+`, sin cero al inicio y de 8 a 15 dígitos en total (lo mismo que exige la API). */
private val E164 = Regex("^\\+[1-9]\\d{7,14}$")

/**
 * Número en E.164 a partir de la lada y lo que escribió la persona: quita espacios, guiones, puntos y
 * paréntesis. Si ya trae `+`, se toma tal cual y la lada no se usa. `null` si no es un número válido.
 */
fun toE164(dialCode: DialCode, number: String): String? {
    val clean = number.replace(SEPARATORS, "")
    if (clean.isEmpty()) return null
    val full = if (clean.startsWith("+")) clean else "+${dialCode.prefix}$clean"
    return full.takeIf { E164.matches(it) }
}
