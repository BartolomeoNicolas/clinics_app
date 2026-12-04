package com.bartolomeo.clinics.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Las tres secciones de la app, con la forma del repo de referencia del profesor:
 * una barra inferior con las secciones y arriba el titulo de la que esta abierta.
 *
 * <p>Las secciones son las tres cosas que el enunciado pide poder hacer desde la
 * interfaz con la sesion iniciada: buscar profesionales (5), ver las reservas
 * propias (7) y conocer el estado de la copia local (6).
 */
data class TabDestination(
    val route: String,
    val title: String,
    val icon: ImageVector,
)

/** Las secciones, en el orden en que aparecen en la barra inferior. */
val TABS: List<TabDestination> = listOf(
    TabDestination(Routes.SEARCH, "Buscar", Icons.Filled.Search),
    TabDestination(Routes.MY_BOOKINGS, "Mis reservas", Icons.AutoMirrored.Filled.List),
    TabDestination(Routes.SYNC_STATUS, "Sincronizacion", Icons.Filled.Sync),
)

/** La seccion a la que pertenece una ruta, o null si la ruta no es una seccion. */
fun tabDe(route: String?): TabDestination? = TABS.firstOrNull { it.route == route }
