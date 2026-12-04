package com.bartolomeo.clinics.app.application.usecase

import com.bartolomeo.clinics.app.domain.model.ReservationPage
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.model.Slot
import com.bartolomeo.clinics.app.domain.ports.out.BookingApiPort

/**
 * Los turnos libres de un profesional.
 *
 * <p>El rango se pide en ISO ("2026-11-24"): lo arma el backend combinando la
 * agenda del catálogo con las ocupaciones de la cátedra.
 */
class GetAvailabilityUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(professionalId: Long, from: String, to: String): List<Slot> =
        booking.availability(professionalId, from, to)
}

/**
 * Las reservas del usuario de la sesión.
 *
 * <p>El backend devuelve solo las del que esta con la sesion: la app nunca
 * pregunta por las de otro.
 */
class ListMyReservationsUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(page: Int = 0, size: Int = 20): ReservationPage =
        booking.myReservations(page, size)
}

/**
 * Cancelar una reserva propia.
 *
 * <p>La cancelacion la hace el backend contra la catedra: la app solo pide.
 */
class CancelReservationUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(processId: Long, reason: String): ReservationProcess =
        booking.cancel(processId, reason)
}

/**
 * Mandar el teléfono que pidió la cátedra.
 *
 * <p>El mensaje sale por Kafka, no por REST: la cátedra lo consume desde ahi.
 * El backend se encarga de esa parte.
 */
class SubmitPhoneUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(processId: Long, phoneNumber: String): ReservationProcess =
        booking.submitPhone(processId, phoneNumber)
}

/**
 * El estado actual de un proceso.
 *
 * <p>El proceso se confirma por Kafka: la app lo consulta para mostrar el
 * resultado, no para esperarlo bloqueada.
 */
class GetReservationProcessUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(processId: Long): ReservationProcess? =
        booking.process(processId)
}
