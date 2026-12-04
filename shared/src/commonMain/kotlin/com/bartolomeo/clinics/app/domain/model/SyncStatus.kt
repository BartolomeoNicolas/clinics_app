package com.bartolomeo.clinics.app.domain.model

/**
 * El estado de la copia local del catálogo.
 *
 * <p>La copia local la tiene el servicio de catálogo; la app muestra en que
 * estado está. `localVersion` es hasta qué versión del catálogo llegó la copia
 * y `remoteVersion` hasta cuál tiene la cátedra: si son iguales, la copia está
 * al día.
 */
data class SyncStatus(
    val localVersion: Long = 0,
    val remoteVersion: Long = 0,
    val oldestAvailableVersion: Long = 0,
    val running: Boolean = false,
    val lastSyncAt: String? = null,
    val lastSyncOutcome: String? = null,
    val lastSyncVersion: Long = 0,
) {
    /** La copia esta al dia: llego a la misma version que la catedra. */
    val alDia: Boolean
        get() = localVersion == remoteVersion
}
