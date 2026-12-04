package com.bartolomeo.clinics.app.domain.model

/**
 * El proceso de una reserva, como lo ve la app.
 *
 * <p>El proceso es el hilo de la reserva: empieza cuando se pide el turno y
 * termina cuando la cátedra confirma o rechaza. Sus estados van de
 * `WAITING_FOR_PHONE` (esperando el teléfono que pide la cátedra) a
 * `PHONE_SUBMITTED` (el teléfono ya salió) y de ahí a `CONFIRMED` o `CANCELLED`.
 *
 * <p>Los nombres de los estados son los del backend: el contrato con la cátedra
 * se decide por `code`, nunca por el texto.
 */
data class ReservationProcess(
    val processId: Long,
    val state: String,
    val professionalId: Long,
    val date: String,
    val startTime: String,
    /** El identificador del proceso en la cátedra. */
    val reservationProcessId: String,
    /** Cuándo vence el retén, según la cátedra. */
    val expiresAt: String,
) {
    companion object {
        const val STATE_WAITING_FOR_PHONE = "WAITING_FOR_PHONE"
        const val STATE_PHONE_SUBMITTED = "PHONE_SUBMITTED"
        const val STATE_CONFIRMED = "CONFIRMED"
        const val STATE_CANCELLED = "CANCELLED"
        const val STATE_EXPIRED = "EXPIRED"
        const val STATE_FAILED = "FAILED"
        const val STATE_INVALID = "INVALID"
    }
}
