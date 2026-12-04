package com.bartolomeo.clinics.app.domain.model

/** Lo que se pide al backend para reservar un turno. */
data class BookingCommand(
    val professionalId: Long,
    val date: String,
    val startTime: String,
)
