package com.bartolomeo.clinics.app

import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.model.ReservationPage
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.model.Slot
import com.bartolomeo.clinics.app.domain.ports.out.BookingApiPort

/**
 * El servicio de reservas de mentira.
 *
 * <p>Guarda lo que se le pidio para que la prueba pueda comprobarlo: la clave
 * de idempotencia que recibio, el telefono que le mandaron y que proceso se
 * toco.
 */
internal class FakeBookingApi(
    var turnos: List<Slot> = listOf(TURNO),
    var proceso: ReservationProcess = PROCESO,
    var error: Exception? = null,
) : BookingApiPort {

    var pedidosDeDisponibilidad = 0
    var creaciones = 0
    var ultimaCreacion: BookingCommand? = null
    var ultimaClaveDeIdempotencia: String? = null
    var telefonosRecibidos = 0
    var ultimoTelefono: String? = null
    var cancelaciones = 0
    var ultimoMotivoDeCancelacion: String? = null

    override suspend fun availability(
        professionalId: Long,
        from: String,
        to: String,
    ): List<Slot> {
        pedidosDeDisponibilidad += 1
        error?.let { throw it }
        return turnos
    }

    override suspend fun create(
        command: BookingCommand,
        idempotencyKey: String,
    ): ReservationProcess {
        creaciones += 1
        ultimaCreacion = command
        ultimaClaveDeIdempotencia = idempotencyKey
        error?.let { throw it }
        return proceso
    }

    override suspend fun submitPhone(processId: Long, phoneNumber: String): ReservationProcess {
        telefonosRecibidos += 1
        ultimoTelefono = phoneNumber
        error?.let { throw it }
        // El proceso avanza, como en el backend: el telefono es lo que hace que
        // la catedra confirme despues.
        proceso = proceso.copy(state = ReservationProcess.STATE_PHONE_SUBMITTED)
        return proceso
    }

    override suspend fun process(processId: Long): ReservationProcess? {
        error?.let { throw it }
        return proceso
    }

    override suspend fun myReservations(page: Int, size: Int): ReservationPage {
        error?.let { throw it }
        return ReservationPage(
            content = listOf(proceso),
            page = page,
            size = size,
            total = 1,
            hasMore = false,
        )
    }

    override suspend fun cancel(processId: Long, reason: String): ReservationProcess {
        cancelaciones += 1
        ultimoMotivoDeCancelacion = reason
        error?.let { throw it }
        return proceso.copy(state = ReservationProcess.STATE_CANCELLED)
    }

    companion object {
        val TURNO = Slot(date = "2026-12-08", startTime = "13:00:00", endTime = "13:30:00")

        val PROCESO = ReservationProcess(
            processId = 3,
            state = ReservationProcess.STATE_WAITING_FOR_PHONE,
            professionalId = 218,
            date = "2026-12-08",
            startTime = "13:00:00",
            reservationProcessId = "process-734b6141",
            expiresAt = "2026-12-01T20:08:44Z",
        )
    }
}
