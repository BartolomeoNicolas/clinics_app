package com.bartolomeo.clinics.app.infrastructure.network

import kotlinx.serialization.Serializable

// Los payloads del catálogo. El servicio de catálogo los manda en camelCase, que
// es como los serializa el backend.

@Serializable
data class CatalogProfessionalPayload(
    val id: Long,
    val categoryId: Long,
    val firstName: String,
    val lastName: String,
    val enabled: Boolean,
)

@Serializable
data class CatalogCategoryPayload(
    val id: Long,
    val name: String,
    val description: String? = null,
    val enabled: Boolean = true,
)

@Serializable
data class CatalogSchedulePayload(
    val id: Long,
    val professionalId: Long,
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String,
    val slotDurationMinutes: Int,
    val enabled: Boolean,
)

@Serializable
data class CatalogSearchPayload(
    val items: List<CatalogProfessionalPayload> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
)
