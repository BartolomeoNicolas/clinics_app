package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bartolomeo.clinics.app.application.usecase.ProfessionalDetail
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.ui.components.ErrorView
import com.bartolomeo.clinics.app.ui.components.Loading

/**
 * La ficha de un profesional: sus datos y su agenda semanal.
 *
 * <p>La agenda viene de la copia local del catálogo. Los turnos libres no se
 * calculan acá: eso lo hace el backend combinando la agenda con las ocupaciones
 * que informa la cátedra.
 */
@Composable
fun ProfessionalDetailScreen(
    detail: ProfessionalDetail?,
    categoryName: String?,
    loading: Boolean,
    error: AppError?,
    onSeeAvailability: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            error != null -> ErrorView(error = error, onRetry = onRetry)
            loading || detail == null -> Loading()
            else -> {
                Text(
                    text = detail.professional.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (categoryName != null) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    text = if (detail.professional.enabled) {
                        "Habilitado para recibir turnos"
                    } else {
                        "Deshabilitado: no acepta reservas"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )

                Text(
                    text = "Agenda semanal",
                    style = MaterialTheme.typography.titleMedium,
                )

                if (detail.schedules.isEmpty()) {
                    Text(
                        text = "No tiene horarios cargados.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    detail.schedules.forEach { regla ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = regla.dayOfWeek,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = "${regla.startTime.substringBeforeLast(':')} a " +
                                        "${regla.endTime.substringBeforeLast(':')}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "Turnos de ${regla.slotDurationMinutes} minutos",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onSeeAvailability,
                    enabled = detail.professional.enabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Ver turnos disponibles")
                }

                TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver")
                }
            }
        }
    }
}
