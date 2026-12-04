package com.bartolomeo.clinics.app.domain.model

/**
 * Un profesional de la copia local del catálogo.
 *
 * <p>La copia local la tiene el servicio de catálogo; la app la consulta por su
 * API. Este modelo es lo que la app entiende de un profesional, no lo que viaja
 * por el cable: de eso se ocupa el adaptador.
 */
data class Professional(
    val id: Long,
    val categoryId: Long,
    val firstName: String,
    val lastName: String,
    val enabled: Boolean,
) {
    /** El nombre como se muestra en las listas. */
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
}
