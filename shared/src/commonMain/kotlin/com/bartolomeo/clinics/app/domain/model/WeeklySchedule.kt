package com.bartolomeo.clinics.app.domain.model

/**
 * Una regla de la agenda semanal de un profesional.
 *
 * <p>Las horas van como texto ISO ("09:30:00") porque la app solo las muestra:
 * el cálculo de los turnos lo hace el backend, que es el que conoce la agenda y
 * las ocupaciones de la cátedra.
 */
data class WeeklySchedule(
    val id: Long,
    val professionalId: Long,
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String,
    val slotDurationMinutes: Int,
    val enabled: Boolean,
)
