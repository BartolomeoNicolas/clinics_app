package com.bartolomeo.clinics.app.domain.ports.out

import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.domain.model.ProfessionalCategory
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.model.ProfessionalPage
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.domain.model.WeeklySchedule

/**
 * El catálogo local.
 *
 * <p>La copia local del catálogo la tiene el servicio de catálogo, y la app la
 * consulta por su API: nunca le pide los profesionales a la cátedra. Que esto
 * sea una llamada HTTP es asunto de la infraestructura.
 */
interface CatalogApiPort {
    /** Las especialidades, para el filtro por categoría. */
    suspend fun categories(): List<ProfessionalCategory>

    /** La búsqueda, con sus filtros, sobre la copia local. */
    suspend fun search(filter: ProfessionalFilter): ProfessionalPage

    /** Un profesional por id, o null si no está en la copia local. */
    suspend fun professional(id: Long): Professional?

    /** La agenda semanal de un profesional. */
    suspend fun weeklySchedules(professionalId: Long): List<WeeklySchedule>

    /** El estado de la copia local: hasta que version llega y cuando se sincronizo. */
    suspend fun syncStatus(): SyncStatus
}
