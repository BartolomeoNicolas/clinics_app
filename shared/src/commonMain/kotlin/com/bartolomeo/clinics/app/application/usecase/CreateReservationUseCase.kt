package com.bartolomeo.clinics.app.application.usecase

import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.ports.out.BookingApiPort
import com.bartolomeo.clinics.app.infrastructure.network.nowEpochMillis
import kotlin.random.Random

/**
 * Reservar un turno.
 *
 * <p>La clave de idempotencia la genera quien pide la reserva y viaja con la
 * peticion: si la app se cae entre pedir el turno y recibir la respuesta, el
 * reintento lleva la misma clave y el backend devuelve la reserva que ya habia
 * hecho en vez de tomar el turno dos veces.
 *
 * <p>Por eso la clave la recibe el caso de uso y no la genera: la genera la
 * pantalla cuando el usuario elige el turno, y se reutiliza mientras ese turno
 * siga sin reservarse.
 */
class CreateReservationUseCase(
    private val booking: BookingApiPort,
) {
    suspend operator fun invoke(
        command: BookingCommand,
        idempotencyKey: String,
    ): ReservationProcess = booking.create(command, idempotencyKey)
}

/**
 * Una clave de idempotencia nueva.
 *
 * <p>El tiempo evita que dos pulsos en el mismo milisegundo la compartan, y el
 * numero al azar agrega el resto de la entropia: si la clave se repitiera, el
 * backend devolveria la reserva anterior en vez de crear una nueva.
 */
internal fun newIdempotencyKey(): String = "app-${nowEpochMillis()}-${Random.nextLong()}"
