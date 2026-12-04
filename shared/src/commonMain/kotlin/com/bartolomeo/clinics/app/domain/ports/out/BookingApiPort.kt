package com.bartolomeo.clinics.app.domain.ports.out

import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.model.ReservationPage
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.model.Slot

/**
 * El servicio de reservas.
 *
 * <p>Declara las operaciones que la app necesita del backend de turnos. Que sean
 * llamadas HTTP es asunto de la infraestructura.
 */
interface BookingApiPort {
    /** Los turnos libres de un profesional en un rango de fechas. */
    suspend fun availability(professionalId: Long, from: String, to: String): List<Slot>

    /** Pide el turno: toma el retén y arranca la confirmación. */
    suspend fun create(command: BookingCommand, idempotencyKey: String): ReservationProcess

    /** Manda el teléfono que pidio la cátedra. */
    suspend fun submitPhone(processId: Long, phoneNumber: String): ReservationProcess

    /** El estado actual del proceso. */
    suspend fun process(processId: Long): ReservationProcess?

    /** Los procesos del usuario de la sesión. */
    suspend fun myReservations(page: Int, size: Int): ReservationPage

    /** Cancela un proceso propio. */
    suspend fun cancel(processId: Long, reason: String): ReservationProcess
}
