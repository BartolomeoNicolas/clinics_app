package com.bartolomeo.clinics.app

import androidx.lifecycle.viewModelScope
import com.bartolomeo.clinics.app.application.usecase.CancelReservationUseCase
import com.bartolomeo.clinics.app.application.usecase.CreateReservationUseCase
import com.bartolomeo.clinics.app.application.usecase.GetAvailabilityUseCase
import com.bartolomeo.clinics.app.application.usecase.GetReservationProcessUseCase
import com.bartolomeo.clinics.app.application.usecase.ListMyReservationsUseCase
import com.bartolomeo.clinics.app.application.usecase.SubmitPhoneUseCase
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import com.bartolomeo.clinics.app.ui.booking.BookingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * El ViewModel de la reserva.
 *
 * <p>Lo que importa acá es la idempotencia: la clave se genera una vez por
 * intento y se reutiliza mientras el turno siga sin reservarse, para que un
 * reintento no abra dos reservas del mismo turno.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BookingViewModelTest {

    /**
     * El ViewModel lanza su corrutina en `viewModelScope`, que es el hilo
     * principal: en una prueba el hilo principal no existe y hay que poner uno
     * virtual. El planificador es el de la prueba, asi que los retardos del
     * ViewModel no son reales.
     */
    private fun pruebaDeViewModel(
        viewModel: BookingViewModel,
        bloque: suspend TestScope.() -> Unit,
    ) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            bloque()
        } finally {
            // La espera puede quedar suspendida: se cancela antes de reiniciar el
            // dispatcher, o la corrutina revienta al reanudarse.
            viewModel.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private fun viewModel(
        api: FakeBookingApi = FakeBookingApi(),
    ): Pair<BookingViewModel, FakeBookingApi> {
        val reservas = api
        return BookingViewModel(
            getAvailability = GetAvailabilityUseCase(reservas),
            createReservation = CreateReservationUseCase(reservas),
            submitPhone = SubmitPhoneUseCase(reservas),
            getProcess = GetReservationProcessUseCase(reservas),
            listMyReservations = ListMyReservationsUseCase(reservas),
            cancelReservation = CancelReservationUseCase(reservas),
        ) to reservas
    }

    @Test
    fun elegirUnTurnoYPedirLaReservaMandaElTurnoELaClave() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)
            viewModel.reserve()
            advanceUntilIdle()

            assertEquals(1, api.creaciones)
            val comando = api.ultimaCreacion
            assertNotNull(comando)
            assertEquals(218L, comando.professionalId)
            assertEquals("2026-12-08", comando.date)
            assertEquals("13:00:00", comando.startTime)
            assertNotNull(api.ultimaClaveDeIdempotencia)
        }
    }

    @Test
    fun unReintentoDespuesDeUnFalloLlevaLaMismaClave() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)

            // El primer intento falla: la respuesta se perdio y hay que reintentar.
            api.error = ApiException(AppError.Connectivity(timedOut = false))
            viewModel.reserve()
            advanceUntilIdle()
            val primera = api.ultimaClaveDeIdempotencia

            api.error = null
            viewModel.reserve()
            advanceUntilIdle()

            // El reintento tiene que llevar la misma clave: con otra, el backend
            // abriria una segunda reserva del mismo turno.
            assertEquals(2, api.creaciones)
            assertNotNull(primera)
            assertEquals(primera, api.ultimaClaveDeIdempotencia)
        }
    }

    @Test
    fun unaReservaHechaLiberaLaClaveParaElSiguienteIntento() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)
            viewModel.reserve()
            advanceUntilIdle()
            val primera = api.ultimaClaveDeIdempotencia

            // La reserva se hizo: ese turno ya esta tomado. Un intento nuevo es
            // otra reserva y necesita otra clave.
            viewModel.selectSlot(
                FakeBookingApi.TURNO.copy(startTime = "14:00:00", endTime = "14:30:00"),
            )
            viewModel.reserve()
            advanceUntilIdle()

            assertTrue(primera != api.ultimaClaveDeIdempotencia)
        }
    }

    @Test
    fun sinTelefonoNoSeMandaNada() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)
            viewModel.reserve()
            advanceUntilIdle()
            val enviosAntes = api.telefonosRecibidos

            viewModel.onPhoneChange("   ")
            viewModel.sendPhone()
            advanceUntilIdle()

            assertEquals(enviosAntes, api.telefonosRecibidos)
            assertNotNull(viewModel.booking.value.error)
        }
    }

    @Test
    fun elTelefonoSeMandaAlProcesoQueSeEstaReservando() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)
            viewModel.reserve()
            runCurrent()

            viewModel.onPhoneChange("+5492615551234")
            viewModel.sendPhone()
            runCurrent()

            assertEquals(1, api.telefonosRecibidos)
            assertEquals("+5492615551234", api.ultimoTelefono)
            assertEquals(
                ReservationProcess.STATE_PHONE_SUBMITTED,
                viewModel.booking.value.process?.state,
            )
        }
    }

    @Test
    fun laEsperaTraeElEstadoFinalCuandoLaCatedraConfirma() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.startBookingFor(218)
            viewModel.selectSlot(FakeBookingApi.TURNO)
            viewModel.reserve()
            // La espera queda suspendida en su retardo: no se la deja correr todavia,
            // porque si llegara al final repetiria las veces sin chances de ver nada.
            runCurrent()

            // La catedra confirma: el proceso pasa a CONFIRMED y la app lo ve.
            api.proceso = api.proceso.copy(state = ReservationProcess.STATE_CONFIRMED)
            advanceUntilIdle()

            assertEquals(
                ReservationProcess.STATE_CONFIRMED,
                viewModel.booking.value.process?.state,
            )
        }
    }

    @Test
    fun lasReservasPropiasSeCarganYLaCancelacionSeVe() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            viewModel.loadMyReservations()
            advanceUntilIdle()
            assertEquals(1, viewModel.myReservations.value.reservations.size)

            viewModel.cancel(3, "Cambio de planes")
            advanceUntilIdle()

            assertEquals(1, api.cancelaciones)
            assertEquals("Cambio de planes", api.ultimoMotivoDeCancelacion)
            assertEquals(
                ReservationProcess.STATE_CANCELLED,
                viewModel.myReservations.value.reservations.first().state,
            )
            assertEquals("Reserva cancelada.", viewModel.myReservations.value.notice)
        }
    }

    @Test
    fun unErrorDelBackendNoRompeLaPantalla() {
        val (viewModel, api) = viewModel()
        pruebaDeViewModel(viewModel) {
            api.error = ApiException(AppError.Backend(status = 409, code = "SLOT_ALREADY_HELD"))

            viewModel.loadMyReservations()
            advanceUntilIdle()

            assertNotNull(viewModel.myReservations.value.error)
            assertNull(viewModel.myReservations.value.reservations.firstOrNull())
        }
    }
}
