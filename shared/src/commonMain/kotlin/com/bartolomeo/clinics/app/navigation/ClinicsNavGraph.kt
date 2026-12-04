package com.bartolomeo.clinics.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.bartolomeo.clinics.app.AppConfig
import com.bartolomeo.clinics.app.isoDate
import com.bartolomeo.clinics.app.ui.auth.AuthEvent
import com.bartolomeo.clinics.app.ui.auth.AuthViewModel
import com.bartolomeo.clinics.app.ui.booking.BookingViewModel
import com.bartolomeo.clinics.app.ui.catalog.CatalogViewModel
import com.bartolomeo.clinics.app.ui.screens.AvailabilityScreen
import com.bartolomeo.clinics.app.ui.screens.BookingResultScreen
import com.bartolomeo.clinics.app.ui.screens.BookingWaitScreen
import com.bartolomeo.clinics.app.ui.screens.LoginScreen
import com.bartolomeo.clinics.app.ui.screens.MainScreen
import com.bartolomeo.clinics.app.ui.screens.MyBookingsScreen
import com.bartolomeo.clinics.app.ui.screens.PhoneRequestScreen
import com.bartolomeo.clinics.app.ui.screens.ProfessionalDetailScreen
import com.bartolomeo.clinics.app.ui.screens.RegisterScreen
import com.bartolomeo.clinics.app.ui.screens.SearchScreen
import com.bartolomeo.clinics.app.ui.screens.SyncStatusScreen

@Composable
fun ClinicsNavGraph(
    navController: NavHostController,
    config: AppConfig,
    authViewModel: AuthViewModel,
    catalogViewModel: CatalogViewModel,
    bookingViewModel: BookingViewModel,
    startDestination: String,
) {
    val authState by authViewModel.state.collectAsState()
    val catalogState by catalogViewModel.state.collectAsState()
    val detail by catalogViewModel.detail.collectAsState()
    val detailLoading by catalogViewModel.detailLoading.collectAsState()
    val detailError by catalogViewModel.detailError.collectAsState()
    val syncStatus by catalogViewModel.syncStatus.collectAsState()
    val syncLoading by catalogViewModel.syncLoading.collectAsState()
    val syncError by catalogViewModel.syncError.collectAsState()
    val availabilityState by bookingViewModel.availability.collectAsState()
    val bookingState by bookingViewModel.booking.collectAsState()
    val myReservationsState by bookingViewModel.myReservations.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Los resultados del flujo de sesion viajan como eventos, no como estado: si
    // fueran un flag, al girar el telefono dispararian la navegacion otra vez.
    LaunchedEffect(Unit) {
        authViewModel.events.collect { event ->
            when (event) {
                AuthEvent.LoggedIn -> navController.navigate(Routes.SEARCH) {
                    popUpTo(Routes.LOGIN) { inclusive = true }
                }

                // El LOGIN ya esta abajo en el pila: volver es exactamente lo que hace
                // popBackStack, y volver a navegar dejaria dos LOGIN seguidos.
                AuthEvent.Registered -> navController.popBackStack()

                // Se sale desde SEARCH, que es la raiz cuando se esta logueado.
                AuthEvent.SessionClosed -> navController.navigate(Routes.LOGIN) {
                    popUpTo(Routes.SEARCH) { inclusive = true }
                }
            }
        }
    }

    MainScreen(
        currentRoute = currentRoute,
        onTabSelected = { ruta ->
            // Como en una barra de secciones: se guarda el estado de la que se deja
            // (para no perder donde se estaba) y no se apila la misma seccion dos
            // veces seguidas.
            navController.navigate(ruta) {
                popUpTo(Routes.SEARCH) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        topBarActions = {
            // Cerrar la sesion vive en el titulo, no en el cuerpo de una pantalla:
            // es una accion de la app, no de la seccion.
            IconButton(onClick = authViewModel::logout) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Cerrar sesion",
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
        ) {

            composable(Routes.LOGIN) {
                LoginScreen(
                    state = authState,
                    onLoginChange = authViewModel::onLoginChange,
                    onPasswordChange = authViewModel::onPasswordChange,
                    onSubmit = authViewModel::submitLogin,
                    onGoToRegister = { navController.navigate(Routes.REGISTER) },
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    state = authState,
                    onLoginChange = authViewModel::onRegisterLoginChange,
                    onPasswordChange = authViewModel::onRegisterPasswordChange,
                    onFirstNameChange = authViewModel::onFirstNameChange,
                    onLastNameChange = authViewModel::onLastNameChange,
                    onEmailChange = authViewModel::onEmailChange,
                    onImageUrlChange = authViewModel::onImageUrlChange,
                    onLangKeyChange = authViewModel::onLangKeyChange,
                    onSubmit = authViewModel::submitRegister,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.SEARCH) {
                // El catalogo se pide cuando aparece la pantalla, no al crear el
                // ViewModel: al abrir la app todavia no hay sesion.
                LaunchedEffect(Unit) {
                    catalogViewModel.loadCatalog()
                }

                SearchScreen(
                    filters = catalogState.filters,
                    results = catalogState.results,
                    categories = catalogState.categories,
                    loading = catalogState.loading,
                    totalElements = catalogState.totalElements,
                    totalPages = catalogState.totalPages,
                    page = catalogState.page,
                    error = catalogState.error,
                    onNameChange = catalogViewModel::onNameChange,
                    onCategoryChange = catalogViewModel::onCategoryChange,
                    onEnabledChange = catalogViewModel::onEnabledChange,
                    onAvailableOnChange = catalogViewModel::onAvailableOnChange,
                    onSearch = { catalogViewModel.search() },
                    onNextPage = catalogViewModel::nextPage,
                    onOpenProfessional = { navController.navigate(Routes.professional(it.toString())) },
                )
            }

            composable(
                route = Routes.PROFESSIONAL,
                arguments = listOf(navArgument(Routes.ARG_PROFESSIONAL_ID) { type = NavType.StringType }),
            ) { entry ->
                val professionalId = entry.arguments
                    ?.getString(Routes.ARG_PROFESSIONAL_ID)
                    .orEmpty()

                // La ficha se pide sola al entrar: la pantalla no sabe de donde sale.
                LaunchedEffect(professionalId) {
                    catalogViewModel.loadDetail(professionalId.toLongOrNull() ?: 0L)
                }

                ProfessionalDetailScreen(
                    detail = detail,
                    categoryName = detail?.professional?.categoryId?.let { categoryId ->
                        catalogState.categories.firstOrNull { it.id == categoryId }?.name
                    },
                    loading = detailLoading,
                    error = detailError,
                    onSeeAvailability = { navController.navigate(Routes.availability(professionalId)) },
                    onBack = { navController.popBackStack() },
                    onRetry = {
                        catalogViewModel.loadDetail(professionalId.toLongOrNull() ?: 0L)
                    },
                )
            }

            composable(
                route = Routes.AVAILABILITY,
                arguments = listOf(navArgument(Routes.ARG_PROFESSIONAL_ID) { type = NavType.StringType }),
            ) { entry ->
                val professionalId = entry.arguments
                    ?.getString(Routes.ARG_PROFESSIONAL_ID)
                    ?.toLongOrNull()
                    ?: 0L

                // Los turnos se piden al entrar: el rango es de hoy a dos semanas.
                LaunchedEffect(professionalId) {
                    bookingViewModel.loadAvailability(
                        professionalId = professionalId,
                        from = isoDate(0),
                        to = isoDate(14),
                    )
                    bookingViewModel.startBookingFor(professionalId)
                }

                AvailabilityScreen(
                    slots = availabilityState.slots,
                    loading = availabilityState.loading,
                    error = availabilityState.error,
                    onSlotSelected = { turno ->
                        // Elegir el turno es pedirlo: la reserva se pide aca, no
                        // en la pantalla siguiente.
                        bookingViewModel.selectSlot(turno)
                        bookingViewModel.reserve()
                        navController.navigate(Routes.bookingWait())
                    },
                    onBack = { navController.popBackStack() },
                    onRetry = {
                        bookingViewModel.loadAvailability(professionalId, isoDate(0), isoDate(14))
                    },
                )
            }

            composable(Routes.BOOKING_WAIT) {
                BookingWaitScreen(
                    process = bookingState.process,
                    loading = bookingState.loading,
                    error = bookingState.error,
                    onRequestPhone = { navController.navigate(Routes.phoneRequest()) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.PHONE_REQUEST) {
                PhoneRequestScreen(
                    process = bookingState.process,
                    phone = bookingState.phone,
                    loading = bookingState.loading,
                    error = bookingState.error,
                    onPhoneChange = bookingViewModel::onPhoneChange,
                    onSubmit = {
                        // Mandar el telefono es el ultimo paso: la pantalla del
                        // resultado muestra como queda el proceso mientras la
                        // catedra confirma por Kafka.
                        bookingViewModel.sendPhone()
                        navController.navigate(Routes.bookingResult())
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.BOOKING_RESULT) {
                BookingResultScreen(
                    process = bookingState.process,
                    loading = bookingState.loading,
                    error = bookingState.error,
                    onSeeBookings = {
                        navController.navigate(Routes.MY_BOOKINGS) {
                            popUpTo(Routes.SEARCH) { inclusive = false }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.MY_BOOKINGS) {
                LaunchedEffect(Unit) {
                    bookingViewModel.loadMyReservations()
                }

                MyBookingsScreen(
                    reservations = myReservationsState.reservations,
                    loading = myReservationsState.loading,
                    error = myReservationsState.error,
                    notice = myReservationsState.notice,
                    total = myReservationsState.total,
                    onCancel = { reserva ->
                        bookingViewModel.cancel(reserva.processId, "Cancelada desde la app")
                    },
                    onRetry = { bookingViewModel.loadMyReservations() },
                    onOpenSyncStatus = { navController.navigate(Routes.SYNC_STATUS) },
                )
            }

            composable(Routes.SYNC_STATUS) {
                LaunchedEffect(Unit) {
                    catalogViewModel.loadSyncStatus()
                }

                SyncStatusScreen(
                    status = syncStatus,
                    loading = syncLoading,
                    error = syncError,
                    onRetry = { catalogViewModel.loadSyncStatus() },
                    onMyBookings = { navController.navigate(Routes.MY_BOOKINGS) },
                )
            }
        }
    }
}
