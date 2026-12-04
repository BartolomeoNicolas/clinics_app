package com.bartolomeo.clinics.app.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import com.bartolomeo.clinics.app.navigation.TABS
import com.bartolomeo.clinics.app.navigation.tabDe

/**
 * La pantalla principal: un titulo arriba que dice en que seccion se esta y una
 * barra inferior con las secciones.
 *
 * <p>La forma es la del repo de referencia del profesor (`MainNavigationScreen`): un
 * `Scaffold` con `TopAppBar` y `NavigationBar`, y la seccion que toca el contenido.
 *
 * <p>La barra solo aparece en las secciones. Las pantallas de sesion (entrar,
 * registrarse) y las del flujo de reserva (detalle, disponibilidad, confirmacion)
 * van a pantalla completa: no tienen seccion a la que volver.
 *
 * <p>Las barras no agregan los insets del sistema porque el `Scaffold` de la app ya
 * los aplico: ponerlos otra vez seria dejar el contenido dos veces mas abajo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    currentRoute: String?,
    onTabSelected: (String) -> Unit,
    topBarActions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val tab = tabDe(currentRoute)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (tab != null) {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = { Text(tab.title) },
                    actions = topBarActions,
                )
            }
        },
        bottomBar = {
            if (tab != null) {
                NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
                    TABS.forEach { destino ->
                        NavigationBarItem(
                            selected = destino.route == currentRoute,
                            onClick = { onTabSelected(destino.route) },
                            icon = {
                                Icon(
                                    imageVector = destino.icon,
                                    contentDescription = destino.title,
                                )
                            },
                            label = { Text(destino.title) },
                        )
                    }
                }
            }
        },
        content = content,
    )
}
