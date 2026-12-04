package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.ui.components.EmptyState
import com.bartolomeo.clinics.app.ui.components.ErrorView
import com.bartolomeo.clinics.app.ui.components.FormBanner
import com.bartolomeo.clinics.app.ui.components.Loading

/**
 * El turno tomado y lo que falta: que la catedra pida el telefono.
 *
 * <p>El reten ya esta tomado en la catedra. Lo que sigue no lo dispara la
 * app: lo pide la catedra, por Kafka, y la app lo muestra cuando llega.
 */
@Composable
fun BookingWaitScreen(
    process: ReservationProcess?,
    loading: Boolean,
    error: AppError?,
    onRequestPhone: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Turno reservado",
            style = MaterialTheme.typography.headlineSmall,
        )

        if (error != null) {
            ErrorView(error = error)
        } else if (process == null) {
            // Todavia no hay proceso: se esta pidiendo el turno.
            FormBanner(text = "Se esta pidiendo el turno a la catedra.")
            Loading()
        } else {
            Text(
                text = "Turno: ${process.date} a las ${process.startTime.substringBeforeLast(':')}",
                style = MaterialTheme.typography.bodyLarge,
            )
            FormBanner(
                text = "El turno queda tomado mientras la catedra confirma. " +
                    "Falta que pida el telefono para completar la reserva.",
            )
            Button(onClick = onRequestPhone, modifier = Modifier.fillMaxWidth()) {
                Text("Cargar el telefono")
            }
        }

        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}

/**
 * El telefono que pidio la catedra.
 *
 * <p>Se manda al backend, que lo publica por Kafka: la catedra lo consume desde
 * ahi y confirma la reserva.
 */
@Composable
fun PhoneRequestScreen(
    process: ReservationProcess?,
    phone: String,
    loading: Boolean,
    error: AppError?,
    onPhoneChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Tu telefono",
            style = MaterialTheme.typography.headlineSmall,
        )
        FormBanner(
            text = "La catedra pidio un telefono para confirmar la reserva.",
        )

        OutlinedTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = { Text("Telefono") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (error != null) {
            ErrorView(error = error)
        }
        if (loading) {
            Loading()
        }

        Button(
            onClick = onSubmit,
            enabled = !loading && phone.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Enviar")
        }

        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}

/**
 * El resultado de la reserva.
 *
 * <p>La confirmacion llega por Kafka: aca se mira como quedo el proceso.
 */
@Composable
fun BookingResultScreen(
    process: ReservationProcess?,
    loading: Boolean,
    error: AppError?,
    onSeeBookings: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = when (process?.state) {
                ReservationProcess.STATE_CONFIRMED -> "Reserva confirmada"
                ReservationProcess.STATE_CANCELLED -> "Reserva cancelada"
                ReservationProcess.STATE_EXPIRED -> "El turno se vencio"
                ReservationProcess.STATE_FAILED -> "La reserva no pudo completarse"
                else -> "Estado de la reserva"
            },
            style = MaterialTheme.typography.headlineSmall,
        )

        if (error != null) {
            ErrorView(error = error)
        } else if (loading) {
            Loading()
        } else if (process != null) {
            Text(
                text = "Turno: ${process.date} a las ${process.startTime.substringBeforeLast(':')}",
                style = MaterialTheme.typography.bodyLarge,
            )
            FormBanner(
                text = "Estado: ${process.state}",
                isError = process.state != ReservationProcess.STATE_CONFIRMED,
            )
        }

        Button(onClick = onSeeBookings, modifier = Modifier.fillMaxWidth()) {
            Text("Ver mis reservas")
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}

/**
 * Las reservas del usuario de la sesion.
 *
 * <p>El backend devuelve solo las propias: la app no puede pedir las de otro.
 */
@Composable
fun MyBookingsScreen(
    reservations: List<ReservationProcess>,
    loading: Boolean,
    error: AppError?,
    notice: String?,
    total: Long,
    onCancel: (ReservationProcess) -> Unit,
    onRetry: () -> Unit,
    onOpenSyncStatus: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (notice != null) {
            FormBanner(text = notice)
        }

        when {
            error != null -> ErrorView(error = error, onRetry = onRetry)
            loading && reservations.isEmpty() -> Loading()
            reservations.isEmpty() -> EmptyState(
                message = "Todavia no tenes reservas.",
            )
            else -> {
                Text(
                    text = "$total reservas",
                    style = MaterialTheme.typography.labelMedium,
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(reservations) { reserva ->
                        ReservationCard(reserva = reserva, onCancel = { onCancel(reserva) })
                    }
                }
            }
        }

        TextButton(onClick = onOpenSyncStatus, modifier = Modifier.fillMaxWidth()) {
            Text("Estado de la sincronizacion")
        }
    }
}

/** La tarjeta de una reserva, con el boton de cancelar si se puede. */
@Composable
private fun ReservationCard(
    reserva: ReservationProcess,
    onCancel: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${reserva.date} a las ${reserva.startTime.substringBeforeLast(':')}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = reserva.state,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (reserva.state == ReservationProcess.STATE_CONFIRMED) {
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancelar")
                }
            }
        }
    }
}
