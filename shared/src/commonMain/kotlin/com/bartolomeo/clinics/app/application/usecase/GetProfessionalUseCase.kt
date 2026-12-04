package com.bartolomeo.clinics.app.application.usecase

import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.domain.model.WeeklySchedule
import com.bartolomeo.clinics.app.domain.ports.out.CatalogApiPort

/**
 * La ficha de un profesional: sus datos y su agenda semanal.
 *
 * <p>Los dos vienen de la copia local del catálogo, así que se piden juntos: la
 * agenda sin la ficha no dice nada, y la ficha sin la agenda no deja reservar.
 */
class GetProfessionalUseCase(
    private val catalog: CatalogApiPort,
) {
    suspend operator fun invoke(professionalId: Long): ProfessionalDetail? {
        val profesional = catalog.professional(professionalId) ?: return null
        val agendas = catalog.weeklySchedules(professionalId)
        return ProfessionalDetail(profesional, agendas)
    }
}

/** La ficha completa: el profesional y cuando atiende. */
data class ProfessionalDetail(
    val professional: Professional,
    val schedules: List<WeeklySchedule>,
)
