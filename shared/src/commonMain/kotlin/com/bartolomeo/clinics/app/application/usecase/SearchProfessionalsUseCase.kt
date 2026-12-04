package com.bartolomeo.clinics.app.application.usecase

import com.bartolomeo.clinics.app.domain.model.ProfessionalCategory
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.model.ProfessionalPage
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.domain.ports.out.CatalogApiPort

/**
 * Buscar profesionales en la copia local del catálogo.
 *
 * <p>La búsqueda es del servicio de catálogo, que es el dueño de la copia. Aquí
 * solo se normaliza el filtro: lo que se busca se busca en la copia local, nunca
 * en la cátedra.
 */
class SearchProfessionalsUseCase(
    private val catalog: CatalogApiPort,
) {
    suspend operator fun invoke(filter: ProfessionalFilter): ProfessionalPage =
        catalog.search(filter.normalizado())

    /** Las especialidades, para el filtro por categoría. */
    suspend fun categories(): List<ProfessionalCategory> = catalog.categories()

    /** El estado de la copia local: hasta qué versión llega. */
    suspend fun syncStatus(): SyncStatus = catalog.syncStatus()

    private fun ProfessionalFilter.normalizado() = copy(
        name = name?.trim()?.takeIf { it.isNotEmpty() },
        availableOn = availableOn?.trim()?.takeIf { it.isNotEmpty() },
    )
}
