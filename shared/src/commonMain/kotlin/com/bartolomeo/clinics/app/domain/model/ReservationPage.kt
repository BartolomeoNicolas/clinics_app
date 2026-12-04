package com.bartolomeo.clinics.app.domain.model

/** Una página de procesos de reserva: los del usuario de la sesión. */
data class ReservationPage(
    val content: List<ReservationProcess>,
    val page: Int,
    val size: Int,
    val total: Long,
    val hasMore: Boolean,
)
