package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.runtime.Composable
import com.bartolomeo.clinics.app.ui.components.NavAction
import com.bartolomeo.clinics.app.ui.components.Placeholder

/**
 * Los turnos libres de un profesional.
 *
 * <p>La grilla real llega con APP-M1-03: el backend arma los turnos combinando la
 * agenda semanal del catálogo con las ocupaciones que informa la cátedra, y la app
 * solo los muestra.
 */
@Composable
fun AvailabilityScreen(
    professionalId: String,
    onSlotSelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    Placeholder(
        title = "Disponibilidad",
        body = "Falta la grilla de turnos libres del profesional $professionalId.",
        actions = listOf(
            NavAction("Reservar un turno") { onSlotSelected("slot-1") },
            NavAction("Volver", onBack),
        ),
    )
}
