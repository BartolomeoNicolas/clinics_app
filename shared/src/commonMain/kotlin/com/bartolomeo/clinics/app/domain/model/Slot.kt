package com.bartolomeo.clinics.app.domain.model

/**
 * Un turno libre.
 *
 * <p>Lo arma el backend combinando la agenda semanal del catálogo con las
 * ocupaciones que informa la cátedra. La app no los calcula: los muestra.
 */
data class Slot(
    val date: String,
    val startTime: String,
    val endTime: String,
)
