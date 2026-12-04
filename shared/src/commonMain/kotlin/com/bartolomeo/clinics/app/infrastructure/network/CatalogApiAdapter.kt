package com.bartolomeo.clinics.app.infrastructure.network

import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.domain.model.ProfessionalCategory
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.model.ProfessionalPage
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.domain.model.WeeklySchedule
import com.bartolomeo.clinics.app.domain.ports.out.CatalogApiPort
import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.url

/**
 * Adaptador saliente del catálogo.
 *
 * <p>Habla con el servicio de catálogo, que es el dueño de la copia local. Todas
 * las respuestas pasan por [ApiClient], así que un 4xx o 5xx sale de acá como
 * `ApiException` y no hay que atraparlo en este archivo.
 */
class CatalogApiAdapter(
    private val api: ApiClient,
    private val baseUrl: String,
) : CatalogApiPort {

    override suspend fun categories(): List<ProfessionalCategory> {
        val response = api.get("$baseUrl/api/catalog/categories")
        return response.body<List<CatalogCategoryPayload>>().map { it.toDomain() }
    }

    override suspend fun search(filter: ProfessionalFilter): ProfessionalPage {
        val response = api.get("$baseUrl/api/catalog/professionals") {
            url {
                // Los filtros vacíos no se mandan: el backend resuelve la búsqueda
                // con lo que le llegue.
                filter.name?.takeIf { it.isNotBlank() }?.let { parameter("name", it) }
                filter.categoryId?.let { parameter("categoryId", it) }
                filter.enabled?.let { parameter("enabled", it) }
                filter.availableOn?.takeIf { it.isNotBlank() }?.let { parameter("availableOn", it) }
                parameter("page", filter.page)
                parameter("size", filter.size)
            }
        }
        val payload = response.body<CatalogSearchPayload>()
        return ProfessionalPage(
            items = payload.items.map { it.toDomain() },
            page = payload.page,
            size = payload.size,
            totalElements = payload.totalElements,
            totalPages = payload.totalPages,
        )
    }

    override suspend fun professional(id: Long): Professional? {
        val response = api.get("$baseUrl/api/catalog/professionals/$id")
        val payload = response.body<CatalogProfessionalPayload>()
        return payload.toDomain()
    }

    override suspend fun weeklySchedules(professionalId: Long): List<WeeklySchedule> {
        val response = api.get("$baseUrl/api/catalog/professionals/$professionalId/weekly-schedules")
        return response.body<List<CatalogSchedulePayload>>().map { it.toDomain() }
    }

    override suspend fun syncStatus(): SyncStatus {
        val response = api.get("$baseUrl/api/sync/status")
        val payload = response.body<SyncStatusPayload>()
        return SyncStatus(
            localVersion = payload.localVersion,
            remoteVersion = payload.remoteVersion,
            oldestAvailableVersion = payload.oldestAvailableVersion,
            running = payload.running,
            lastSyncAt = payload.lastSyncAt,
            lastSyncOutcome = payload.lastSyncOutcome,
            lastSyncVersion = payload.lastSyncVersion,
        )
    }
}

private fun CatalogProfessionalPayload.toDomain() = Professional(
    id = id,
    categoryId = categoryId,
    firstName = firstName,
    lastName = lastName,
    enabled = enabled,
)

private fun CatalogCategoryPayload.toDomain() = ProfessionalCategory(
    id = id,
    name = name,
    description = description.orEmpty(),
    enabled = enabled,
)

private fun CatalogSchedulePayload.toDomain() = WeeklySchedule(
    id = id,
    professionalId = professionalId,
    dayOfWeek = dayOfWeek,
    startTime = startTime,
    endTime = endTime,
    slotDurationMinutes = slotDurationMinutes,
    enabled = enabled,
)
