package com.bartolomeo.clinics.app

import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.ports.out.SessionTokenProvider
import com.bartolomeo.clinics.app.infrastructure.network.ApiClient
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import com.bartolomeo.clinics.app.infrastructure.network.BookingApiAdapter
import com.bartolomeo.clinics.app.infrastructure.network.createHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * El adaptador de las reservas contra el puerto en memoria de Ktor.
 *
 * <p>Lo que se comprueba es el contrato con el servicio de turnos: que la
 * cabecera de idempotencia viaje, que el telefono se mande en el cuerpo y que la
 * respuesta se traduzca al modelo del dominio.
 */
class BookingApiAdapterTest {

    private fun adapter(engine: MockEngine): BookingApiAdapter {
        val provider = object : SessionTokenProvider {
            override suspend fun token(): String? = null
        }
        return BookingApiAdapter(
            api = ApiClient(createHttpClient(engine = engine, tokenProvider = provider)),
            baseUrl = BASE,
        )
    }

    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun laReservaViajaConLaClaveDeIdempotencia() = runTest {
        var idempotency: String? = null
        var cuerpo = ""
        val engine = MockEngine { request ->
            idempotency = request.headers["Idempotency-Key"]
            // El cuerpo se lee del TextContent: toString() da solo un adelanto.
            cuerpo = (request.body as? TextContent)?.text.orEmpty()
            json(PROCESS_JSON, HttpStatusCode.Created)
        }

        adapter(engine).create(
            BookingCommand(professionalId = 202, date = "2026-11-24", startTime = "11:30:00"),
            idempotencyKey = "app-123",
        )

        assertEquals("app-123", idempotency)
        assertTrue(cuerpo.contains("202"), cuerpo)
        assertTrue(cuerpo.contains("11:30:00"), cuerpo)
    }

    @Test
    fun laReservaSeTraduceAlModeloDelDominio() = runTest {
        val engine = MockEngine { json(PROCESS_JSON, HttpStatusCode.Created) }

        val proceso = adapter(engine).create(
            BookingCommand(professionalId = 202, date = "2026-11-24", startTime = "11:30:00"),
            idempotencyKey = "app-123",
        )

        assertEquals(3L, proceso.processId)
        assertEquals("WAITING_FOR_PHONE", proceso.state)
        assertEquals(202L, proceso.professionalId)
        assertEquals("process-734b6141", proceso.reservationProcessId)
    }

    @Test
    fun elTelefonoVaEnElCuerpo() = runTest {
        var cuerpo = ""
        val engine = MockEngine { request ->
            // El cuerpo se lee del TextContent: toString() da solo un adelanto.
            cuerpo = (request.body as? TextContent)?.text.orEmpty()
            json(PROCESS_JSON)
        }

        adapter(engine).submitPhone(3L, "+5492615551234")

        assertTrue(cuerpo.contains("+5492615551234"), cuerpo)
    }

    @Test
    fun losTurnosLibresSeTraducen() = runTest {
        val engine = MockEngine { json(SLOTS_JSON) }

        val turnos = adapter(engine).availability(202, "2026-11-24", "2026-12-06")

        assertEquals(2, turnos.size)
        assertEquals("2026-11-24", turnos.first().date)
        assertEquals("11:30:00", turnos.first().startTime)
    }

    @Test
    fun lasReservasPropiasVienenPaginadas() = runTest {
        val engine = MockEngine { json(PAGE_JSON) }

        val pagina = adapter(engine).myReservations(0, 20)

        assertEquals(1, pagina.content.size)
        assertEquals(1L, pagina.total)
        assertTrue(!pagina.hasMore)
    }

    @Test
    fun unProcesoAjenoResponde404YNoHayProceso() = runTest {
        val engine = MockEngine {
            json("""{"title":"Not found","status":404,"code":"not-found"}""", HttpStatusCode.NotFound)
        }

        val exception = assertFailsWith<ApiException> { adapter(engine).process(999) }

        assertEquals(AppError.Backend(status = 404, code = "not-found"), exception.error)
    }

    @Test
    fun unProcesoQueNoExisteNoEsUnErrorDeRed() = runTest {
        // El backend responde 404 con el cuerpo vacio en algunos casos: eso es un
        // proceso que no existe, no un problema de conectividad.
        val engine = MockEngine { respond("", HttpStatusCode.NotFound) }

        val exception = assertFailsWith<ApiException> { adapter(engine).process(999) }

        assertTrue(exception.error is AppError.Backend, exception.error.toString())
    }

    @Test
    fun elProcesoSeTraduceAlModeloDelDominio() = runTest {
        val engine = MockEngine { json(PROCESS_JSON) }

        val proceso = adapter(engine).process(3L)

        assertEquals(3L, proceso?.processId)
        assertEquals("WAITING_FOR_PHONE", proceso?.state)
    }

    private companion object {
        const val BASE = "http://localhost:8099"

        val PROCESS_JSON = """
            {
              "processId": 3,
              "state": "WAITING_FOR_PHONE",
              "professionalId": 202,
              "date": "2026-11-24",
              "startTime": "11:30:00",
              "reservationProcessId": "process-734b6141",
              "expiresAt": "2026-11-21T20:08:44Z"
            }
        """.trimIndent()

        val SLOTS_JSON = """
            [
              {"date":"2026-11-24","startTime":"11:30:00","endTime":"12:00:00"},
              {"date":"2026-11-24","startTime":"12:00:00","endTime":"12:30:00"}
            ]
        """.trimIndent()

        val PAGE_JSON = """
            {
              "content": [
                {
                  "processId": 3,
                  "state": "CONFIRMED",
                  "professionalId": 202,
                  "date": "2026-11-24",
                  "startTime": "11:30:00",
                  "reservationProcessId": "process-734b6141",
                  "expiresAt": "2026-11-21T20:08:44Z"
                }
              ],
              "page": 0,
              "size": 20,
              "total": 1,
              "hasMore": false
            }
        """.trimIndent()
    }
}
