package com.bartolomeo.clinics.app.infrastructure.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Los payloads de las reservas. El backend los manda en camelCase, salvo los
// nombres de la sesion, que vienen en snake_case.

@Serializable
data class SlotPayload(
    val date: String,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class ReservationProcessPayload(
    val processId: Long,
    val state: String,
    val professionalId: Long,
    val date: String,
    val startTime: String,
    val reservationProcessId: String = "",
    val expiresAt: String = "",
)

@Serializable
data class ReservationPagePayload(
    val content: List<ReservationProcessPayload> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val total: Long = 0,
    val hasMore: Boolean = false,
)

@Serializable
data class CreateReservationPayload(
    val professionalId: Long,
    val date: String,
    val startTime: String,
)

@Serializable
data class SubmitPhonePayload(
    val phoneNumber: String,
)

@Serializable
data class CancelReservationPayload(
    val reason: String? = null,
)

/** El estado de la copia local del catálogo, que sirve el servicio de catálogo. */
@Serializable
data class SyncStatusPayload(
    val localVersion: Long = 0,
    val remoteVersion: Long = 0,
    val oldestAvailableVersion: Long = 0,
    val running: Boolean = false,
    val lastSyncAt: String? = null,
    val lastSyncOutcome: String? = null,
    val lastSyncVersion: Long = 0,
)
