package com.bartolomeo.clinics.app

import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.ports.out.SessionTokenProvider
import com.bartolomeo.clinics.app.infrastructure.network.ApiClient
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import com.bartolomeo.clinics.app.infrastructure.network.CatalogApiAdapter
import com.bartolomeo.clinics.app.infrastructure.network.createHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * El adaptador del catálogo contra el puerto en memoria de Ktor.
 *
 * <p>Lo que se comprueba es el contrato con el servicio de catálogo: que se
 * peguen los filtros y solo los que estan puestos, y que la respuesta se
 * traduzca al modelo del dominio.
 */
class CatalogApiAdapterTest {

    /** El mock tiene que declarar el content-type: sin el, Ktor no elige el serializador. */
    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun adapter(engine: MockEngine): CatalogApiAdapter {
        val provider = object : SessionTokenProvider {
            override suspend fun token(): String? = null
        }
        return CatalogApiAdapter(
            api = ApiClient(createHttpClient(engine = engine, tokenProvider = provider)),
            baseUrl = BASE,
        )
    }

    @Test
    fun laBusquedaPegaSoloLosFiltrosQueEstanPuestos() = runTest {
        var url = ""
        val engine = MockEngine { request ->
            url = request.url.toString()
            json(SEARCH_JSON)
        }

        adapter(engine).search(
            ProfessionalFilter(name = "Ana", categoryId = 7, enabled = true, page = 2, size = 10),
        )

        assertTrue(url.contains("name=Ana"), url)
        assertTrue(url.contains("categoryId=7"), url)
        assertTrue(url.contains("enabled=true"), url)
        assertTrue(url.contains("page=2"), url)
        assertTrue(url.contains("size=10"), url)
    }

    @Test
    fun losFiltrosVaciosNoSeMandan() = runTest {
        var url = ""
        val engine = MockEngine { request ->
            url = request.url.toString()
            json(SEARCH_JSON)
        }

        adapter(engine).search(ProfessionalFilter(name = "  ", availableOn = ""))

        assertTrue(!url.contains("name="), url)
        assertTrue(!url.contains("availableOn="), url)
        assertTrue(!url.contains("categoryId="), url)
        assertTrue(!url.contains("enabled="), url)
    }

    @Test
    fun laBusquedaSeTraduceAlModeloDelDominio() = runTest {
        val engine = MockEngine { json(SEARCH_JSON) }

        val pagina = adapter(engine).search(ProfessionalFilter())

        assertEquals(1, pagina.items.size)
        assertEquals(21L, pagina.totalElements)
        assertEquals(2, pagina.totalPages)
        val profesional = pagina.items.first()
        assertEquals(218L, profesional.id)
        assertEquals("Romina", profesional.firstName)
        assertEquals("Acosta", profesional.lastName)
        assertTrue(profesional.enabled)
        assertEquals("Romina Acosta", profesional.fullName)
    }

    @Test
    fun lasEspecialidadesSeTraducen() = runTest {
        val engine = MockEngine { json(CATEGORIES_JSON) }

        val categorias = adapter(engine).categories()

        assertEquals(1, categorias.size)
        assertEquals("Cardiologia", categorias.first().name)
    }

    @Test
    fun unErrorDelBackendLlegaComoExcepcionTipada() = runTest {
        val engine = MockEngine {
            json(
                """{"title":"Not found","status":404,"code":"not-found"}""",
                HttpStatusCode.NotFound,
            )
        }

        val exception = assertFailsWith<ApiException> {
            adapter(engine).professional(999)
        }

        assertEquals(AppError.Backend(status = 404, code = "not-found"), exception.error)
    }

    private companion object {
        const val BASE = "http://localhost:8098"

        val SEARCH_JSON = """
            {
              "items": [
                {
                  "id": 218,
                  "categoryId": 107,
                  "firstName": "Romina",
                  "lastName": "Acosta",
                  "enabled": true,
                  "createdAt": "2026-09-01T03:00:00Z",
                  "updatedAt": "2026-09-01T03:00:00Z"
                }
              ],
              "page": 0,
              "size": 20,
              "totalElements": 21,
              "totalPages": 2
            }
        """.trimIndent()

        val CATEGORIES_JSON = """
            [
              {
                "id": 107,
                "name": "Cardiologia",
                "description": "Corazon",
                "enabled": true
              }
            ]
        """.trimIndent()
    }
}
