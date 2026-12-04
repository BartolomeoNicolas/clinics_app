package com.bartolomeo.clinics.app.domain.model

/**
 * Los filtros de la búsqueda de profesionales.
 *
 * <p>Todos opcionales, y los que quedan vacíos no se mandan: el backend resuelve
 * la búsqueda sobre la copia local con lo que le llegue.
 *
 * <p>Son los cuatro filtros que pide el enunciado: especialidad, nombre, estado
 * habilitado y disponibilidad.
 */
data class ProfessionalFilter(
    val name: String? = null,
    val categoryId: Long? = null,
    val enabled: Boolean? = null,
    /** El día en el que se busca disponibilidad, en ISO ("2026-11-24"). */
    val availableOn: String? = null,
    val page: Int = 0,
    val size: Int = 20,
) {
    /** Si hay algo que filtrar: si no, la búsqueda es la lista completa. */
    val tieneFiltros: Boolean
        get() = !name.isNullOrBlank() || categoryId != null || enabled != null || !availableOn.isNullOrBlank()
}
