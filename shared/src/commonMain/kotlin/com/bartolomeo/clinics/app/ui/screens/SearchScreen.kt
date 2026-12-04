package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.ui.catalog.CatalogFilters
import com.bartolomeo.clinics.app.ui.components.EmptyState
import com.bartolomeo.clinics.app.ui.components.ErrorView
import com.bartolomeo.clinics.app.ui.components.Loading

/**
 * Buscar profesionales en la copia local del catálogo.
 *
 * <p>Los cuatro filtros que pide el enunciado: especialidad, nombre, estado
 * habilitado y disponibilidad. La búsqueda se resuelve en el servicio de catálogo,
 * que es el dueño de la copia local; la app no le pide nada a la cátedra.
 */
@Composable
fun SearchScreen(
    filters: CatalogFilters,
    results: List<Professional>,
    categories: List<com.bartolomeo.clinics.app.domain.model.ProfessionalCategory>,
    loading: Boolean,
    totalElements: Long,
    totalPages: Int,
    page: Int,
    error: com.bartolomeo.clinics.app.domain.error.AppError?,
    onNameChange: (String) -> Unit,
    onCategoryChange: (Long?) -> Unit,
    onEnabledChange: (Boolean?) -> Unit,
    onAvailableOnChange: (String) -> Unit,
    onSearch: () -> Unit,
    onNextPage: () -> Unit,
    onOpenProfessional: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = filters.name,
            onValueChange = onNameChange,
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = filters.enabled == null,
                onClick = { onEnabledChange(null) },
                label = { Text("Todos") },
            )
            FilterChip(
                selected = filters.enabled == true,
                onClick = { onEnabledChange(true) },
                label = { Text("Habilitados") },
            )
            FilterChip(
                selected = filters.enabled == false,
                onClick = { onEnabledChange(false) },
                label = { Text("Deshabilitados") },
            )
        }

        if (categories.isNotEmpty()) {
            LazyRowFiltros(
                categories = categories,
                selected = filters.categoryId,
                onSelect = onCategoryChange,
            )
        }

        OutlinedTextField(
            value = filters.availableOn,
            onValueChange = onAvailableOnChange,
            label = { Text("Disponible el dia (AAAA-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = onSearch,
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (loading) "Buscando..." else "Buscar")
        }

        when {
            error != null -> ErrorView(error = error, onRetry = onSearch)
            loading && results.isEmpty() -> Loading()
            results.isEmpty() -> EmptyState(
                message = "No hay profesionales que coincidan con el filtro.",
            )
            else -> {
                Text(
                    text = "$totalElements profesionales",
                    style = MaterialTheme.typography.labelMedium,
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results) { profesional ->
                        ProfessionalCard(
                            profesional = profesional,
                            onClick = { onOpenProfessional(profesional.id) },
                        )
                    }
                }
                if (page + 1 < totalPages) {
                    TextButton(onClick = onNextPage, modifier = Modifier.fillMaxWidth()) {
                        Text("Ver mas")
                    }
                }
            }
        }
    }
}

/** Los filtros por especialidad, en una fila que se desliza. */
@Composable
private fun LazyRowFiltros(
    categories: List<com.bartolomeo.clinics.app.domain.model.ProfessionalCategory>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("Todas") },
            )
        }
        items(categories) { categoria ->
            FilterChip(
                selected = selected == categoria.id,
                onClick = { onSelect(categoria.id) },
                label = { Text(categoria.name) },
            )
        }
    }
}

/** La tarjeta de un profesional en la lista, como en el repo de referencia. */
@Composable
fun ProfessionalCard(
    profesional: Professional,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = profesional.fullName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (profesional.enabled) "Habilitado" else "Deshabilitado",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
