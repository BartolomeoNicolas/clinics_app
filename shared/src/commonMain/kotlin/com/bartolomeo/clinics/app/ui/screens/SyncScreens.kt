package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.ui.components.ErrorView
import com.bartolomeo.clinics.app.ui.components.Loading

/**
 * El estado de la copia local del catálogo.
 *
 * <p>La copia la tiene el servicio de catálogo; la app muestra hasta que versión
 * llega y si está al día con la cátedra.
 */
@Composable
fun SyncStatusScreen(
    status: SyncStatus?,
    loading: Boolean,
    error: AppError?,
    onRetry: () -> Unit,
    onMyBookings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Estado de la sincronizacion",
            style = MaterialTheme.typography.headlineSmall,
        )

        when {
            error != null -> ErrorView(error = error, onRetry = onRetry)
            loading && status == null -> Loading()
            status != null -> {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Version local: ${status.localVersion}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Version de la catedra: ${status.remoteVersion}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "La copia esta ${if (status.alDia) "al dia" else "desactualizada"}.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        status.lastSyncAt?.let { momento ->
                            Text(
                                text = "Ultima sincronizacion: $momento",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        status.lastSyncOutcome?.let { resultado ->
                            Text(
                                text = "Resultado: $resultado",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text("Actualizar")
                }
            }
        }

        TextButton(onClick = onMyBookings, modifier = Modifier.fillMaxWidth()) {
            Text("Ver mis reservas")
        }
    }
}
