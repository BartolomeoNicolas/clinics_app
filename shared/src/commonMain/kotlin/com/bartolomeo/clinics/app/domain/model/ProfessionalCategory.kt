package com.bartolomeo.clinics.app.domain.model

/** Una especialidad del catálogo: el filtro por categoría de la búsqueda. */
data class ProfessionalCategory(
    val id: Long,
    val name: String,
    val description: String,
    val enabled: Boolean,
)
