package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.Slot
import com.bartolomeo.clinics.app.ui.components.EmptyState
import com.bartolomeo.clinics.app.ui.components.ErrorView
import com.bartolomeo.clinics.app.ui.components.Loading

/**
 * Los turnos libres de un profesional.
 *
 * <p>La lista la arma el backend: combina la agenda semanal del catálogo con las
 * ocupaciones que informa la cátedra. La app solo muestra y deja elegir uno.
 */
@Composable
fun AvailabilityScreen(
    slots: List<Slot>,
    loading: Boolean,
    error: AppError?,
    onSlotSelected: (Slot) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Turnos disponibles",
            style = MaterialTheme.typography.headlineSmall,
        )

        when {
            error != null -> ErrorView(error = error, onRetry = onRetry)
            loading -> Loading()
            slots.isEmpty() -> EmptyState(
                message = "No hay turnos libres en este rango de dias.",
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(slots) { turno ->
                        SlotCard(slot = turno, onClick = { onSlotSelected(turno) })
                    }
                }
                TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver")
                }
            }
        }
    }
}

/** La tarjeta de un turno, como en el repo de referencia. */
@Composable
private fun SlotCard(
    slot: Slot,
    onClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = slot.date,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "${slot.startTime.substringBeforeLast(':')} a ${slot.endTime.substringBeforeLast(':')}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text("Reservar")
            }
        }
    }
}
