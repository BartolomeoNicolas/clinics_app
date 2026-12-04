package com.bartolomeo.clinics.app.domain.model

/** Una página de profesionales, con lo que hace falta para paginar. */
data class ProfessionalPage(
    val items: List<Professional>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
) {
    val hayMas: Boolean
        get() = page + 1 < totalPages
}
