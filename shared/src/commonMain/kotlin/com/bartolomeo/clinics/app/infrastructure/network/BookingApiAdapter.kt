package com.bartolomeo.clinics.app.infrastructure.network

import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.model.ReservationPage
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.model.Slot
import com.bartolomeo.clinics.app.domain.ports.out.BookingApiPort
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.contentType

/**
 * Adaptador saliente del servicio de reservas.
 *
 * <p>Todas las respuestas pasan por [ApiClient], así que un 4xx o 5xx sale de
 * acá como `ApiException` y no hay que atraparlo en este archivo.
 */
class BookingApiAdapter(
    private val api: ApiClient,
    private val baseUrl: String,
) : BookingApiPort {

    override suspend fun availability(
        professionalId: Long,
        from: String,
        to: String,
    ): List<Slot> {
        val response = api.get("$baseUrl/api/professionals/$professionalId/availability") {
            url {
                parameter("from", from)
                parameter("to", to)
            }
        }
        return response.body<List<SlotPayload>>().map { it.toDomain() }
    }

    override suspend fun create(
        command: BookingCommand,
        idempotencyKey: String,
    ): ReservationProcess {
        val response = api.post("$baseUrl/api/reservations") {
            contentType(ContentType.Application.Json)
            // La clave de idempotencia viaja en la cabecera: si la app se cae y
            // reintenta, el backend no abre dos reservas del mismo turno.
            header("Idempotency-Key", idempotencyKey)
            setBody(
                CreateReservationPayload(
                    professionalId = command.professionalId,
                    date = command.date,
                    startTime = command.startTime,
                ),
            )
        }
        return response.body<ReservationProcessPayload>().toDomain()
    }

    override suspend fun submitPhone(processId: Long, phoneNumber: String): ReservationProcess {
        val response = api.post("$baseUrl/api/reservations/$processId/phone") {
            contentType(ContentType.Application.Json)
            setBody(SubmitPhonePayload(phoneNumber = phoneNumber))
        }
        return response.body<ReservationProcessPayload>().toDomain()
    }

    override suspend fun process(processId: Long): ReservationProcess? {
        val response = api.get("$baseUrl/api/reservations/$processId")
        return response.body<ReservationProcessPayload>().toDomain()
    }

    override suspend fun myReservations(page: Int, size: Int): ReservationPage {
        val response = api.get("$baseUrl/api/reservations") {
            url {
                parameter("page", page)
                parameter("size", size)
            }
        }
        val payload = response.body<ReservationPagePayload>()
        return ReservationPage(
            content = payload.content.map { it.toDomain() },
            page = payload.page,
            size = payload.size,
            total = payload.total,
            hasMore = payload.hasMore,
        )
    }

    override suspend fun cancel(processId: Long, reason: String): ReservationProcess {
        val response = api.post("$baseUrl/api/reservations/$processId/cancel") {
            contentType(ContentType.Application.Json)
            setBody(CancelReservationPayload(reason = reason))
        }
        return response.body<ReservationProcessPayload>().toDomain()
    }
}

private fun SlotPayload.toDomain() = Slot(
    date = date,
    startTime = startTime,
    endTime = endTime,
)

private fun ReservationProcessPayload.toDomain() = ReservationProcess(
    processId = processId,
    state = state,
    professionalId = professionalId,
    date = date,
    startTime = startTime,
    reservationProcessId = reservationProcessId,
    expiresAt = expiresAt,
)
