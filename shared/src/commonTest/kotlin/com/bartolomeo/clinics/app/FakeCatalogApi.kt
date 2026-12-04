package com.bartolomeo.clinics.app

import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.domain.model.ProfessionalCategory
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.model.ProfessionalPage
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.domain.model.WeeklySchedule
import com.bartolomeo.clinics.app.domain.ports.out.CatalogApiPort

/**
 * El catálogo de mentira.
 *
 * <p>Es un doble, no un mock: guarda lo que se le pidio y devuelve lo que se
 * le dice que devuelva. El ViewModel se prueba contra esto, sin HTTP y sin
 * servidor.
 */
internal class FakeCatalogApi(
    var categorias: List<ProfessionalCategory> = listOf(CATEGORIA),
    var profesionales: List<Professional> = listOf(PROFESIONAL),
    var error: Exception? = null,
) : CatalogApiPort {

    var busquedas = 0
    var ultimoFiltro: ProfessionalFilter? = null
    var cargasDeEstado = 0

    override suspend fun categories(): List<ProfessionalCategory> {
        error?.let { throw it }
        return categorias
    }

    override suspend fun search(filter: ProfessionalFilter): ProfessionalPage {
        busquedas += 1
        ultimoFiltro = filter
        error?.let { throw it }
        return ProfessionalPage(
            items = profesionales,
            page = filter.page,
            size = filter.size,
            totalElements = profesionales.size.toLong(),
            totalPages = 1,
        )
    }

    override suspend fun professional(id: Long): Professional? {
        error?.let { throw it }
        return profesionales.firstOrNull { it.id == id }
    }

    override suspend fun weeklySchedules(professionalId: Long): List<WeeklySchedule> {
        error?.let { throw it }
        return listOf(AGENDA)
    }

    override suspend fun syncStatus(): SyncStatus {
        cargasDeEstado += 1
        error?.let { throw it }
        return SyncStatus(
            localVersion = 42,
            remoteVersion = 42,
            oldestAvailableVersion = 10,
            running = false,
            lastSyncAt = "2026-12-01T10:00:00Z",
            lastSyncOutcome = "OK",
            lastSyncVersion = 42,
        )
    }

    companion object {
        val CATEGORIA = ProfessionalCategory(
            id = 107,
            name = "Cardiologia",
            description = "Corazon",
            enabled = true,
        )

        val PROFESIONAL = Professional(
            id = 218,
            categoryId = 107,
            firstName = "Romina",
            lastName = "Acosta",
            enabled = true,
        )

        val AGENDA = WeeklySchedule(
            id = 301,
            professionalId = 218,
            dayOfWeek = "TUESDAY",
            startTime = "13:00:00",
            endTime = "16:00:00",
            slotDurationMinutes = 30,
            enabled = true,
        )
    }
}
