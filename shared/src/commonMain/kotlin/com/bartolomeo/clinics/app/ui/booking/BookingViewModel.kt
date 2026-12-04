package com.bartolomeo.clinics.app.ui.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bartolomeo.clinics.app.application.usecase.CancelReservationUseCase
import com.bartolomeo.clinics.app.application.usecase.CreateReservationUseCase
import com.bartolomeo.clinics.app.application.usecase.GetAvailabilityUseCase
import com.bartolomeo.clinics.app.application.usecase.GetReservationProcessUseCase
import com.bartolomeo.clinics.app.application.usecase.ListMyReservationsUseCase
import com.bartolomeo.clinics.app.application.usecase.SubmitPhoneUseCase
import com.bartolomeo.clinics.app.application.usecase.newIdempotencyKey
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.BookingCommand
import com.bartolomeo.clinics.app.domain.model.ReservationProcess
import com.bartolomeo.clinics.app.domain.model.Slot
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Los turnos de un profesional, con el que se esta mirando. */
data class AvailabilityUiState(
    val loading: Boolean = false,
    val slots: List<Slot> = emptyList(),
    val professionalId: Long = 0,
    val error: AppError? = null,
)

/** El proceso de la reserva en curso. */
data class BookingUiState(
    val loading: Boolean = false,
    val process: ReservationProcess? = null,
    val error: AppError? = null,
    /** El teléfono que se escribe. */
    val phone: String = "",
    /** El turno elegido, mientras se espera la confirmacion. */
    val slot: Slot? = null,
    val professionalId: Long = 0,
)

/** Las reservas del usuario. */
data class MyReservationsUiState(
    val loading: Boolean = false,
    val reservations: List<ReservationProcess> = emptyList(),
    val page: Int = 0,
    val total: Long = 0,
    val hasMore: Boolean = false,
    val error: AppError? = null,
    val notice: String? = null,
)

/**
 * El flujo de la reserva: disponibilidad, retén, teléfono y resultado.
 *
 * <p>El proceso se confirma por Kafka, así que la app no espera bloqueada: mira
 * el estado cada tanto y sigue cuando la cátedra confirma.
 */
class BookingViewModel(
    private val getAvailability: GetAvailabilityUseCase,
    private val createReservation: CreateReservationUseCase,
    private val submitPhone: SubmitPhoneUseCase,
    private val getProcess: GetReservationProcessUseCase,
    private val listMyReservations: ListMyReservationsUseCase,
    private val cancelReservation: CancelReservationUseCase,
) : ViewModel() {

    private val _availability = MutableStateFlow(AvailabilityUiState())
    val availability: StateFlow<AvailabilityUiState> = _availability.asStateFlow()

    private val _booking = MutableStateFlow(BookingUiState())
    val booking: StateFlow<BookingUiState> = _booking.asStateFlow()

    private val _myReservations = MutableStateFlow(MyReservationsUiState())
    val myReservations: StateFlow<MyReservationsUiState> = _myReservations.asStateFlow()

    /**
     * La clave de idempotencia del turno que se esta reservando.
     *
     * <p>Se genera una vez por turno elegido y se reutiliza mientras ese turno
     * siga sin reservarse: un reintento no puede abrir dos reservas del mismo
     * turno.
     */
    private var clavePendiente: String? = null

    private var esperas: Job? = null

    // ------------------------------------------------------------ disponibilidad

    fun loadAvailability(professionalId: Long, from: String, to: String) {
        viewModelScope.launch {
            _availability.update { it.copy(loading = true, error = null, professionalId = professionalId) }
            try {
                val slots = getAvailability(professionalId, from, to)
                _availability.update { it.copy(loading = false, slots = slots) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _availability.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    // ------------------------------------------------------------------ reserva

    /** El profesional del que se estan viendo los turnos. */
    fun startBookingFor(professionalId: Long) {
        _booking.update { it.copy(professionalId = professionalId) }
    }

    /** Elige un turno: todavia no se reserva, solo queda marcado. */
    fun selectSlot(slot: Slot) {
        _booking.update {
            it.copy(
                slot = slot,
                phone = "",
                error = null,
                process = null,
            )
        }
        if (clavePendiente == null) {
            clavePendiente = newIdempotencyKey()
        }
    }

    /** Pide el turno: toma el retén en la cátedra y arranca la confirmación. */
    fun reserve() {
        val actual = _booking.value
        val slot = actual.slot ?: return
        val clave = clavePendiente ?: newIdempotencyKey().also { clavePendiente = it }

        viewModelScope.launch {
            _booking.update { it.copy(loading = true, error = null) }
            try {
                val proceso = createReservation(
                    BookingCommand(
                        professionalId = actual.professionalId,
                        date = slot.date,
                        startTime = slot.startTime,
                    ),
                    clave,
                )
                _booking.update { it.copy(loading = false, process = proceso) }
                // La reserva quedo creada: la clave ya sirvio y la proxima reserva
                // necesita una nueva.
                clavePendiente = null
                esperarConfirmacion(proceso.processId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _booking.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    /** El teléfono que se escribe. */
    fun onPhoneChange(value: String) =
        _booking.update { it.copy(phone = value) }

    /** Manda el teléfono que pidió la cátedra. */
    fun sendPhone() {
        val proceso = _booking.value.process ?: return
        val telefono = _booking.value.phone.trim()
        if (telefono.isEmpty()) {
            _booking.update { it.copy(error = AppError.Backend(status = 400, code = "validation-error")) }
            return
        }
        viewModelScope.launch {
            _booking.update { it.copy(loading = true, error = null) }
            try {
                val actualizado = submitPhone(proceso.processId, telefono)
                _booking.update { it.copy(loading = false, process = actualizado) }
                esperarConfirmacion(actualizado.processId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _booking.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    /**
     * Espera la confirmación de la cátedra.
     *
     * <p>La confirmación llega por Kafka y el backend la asienta sola: la app
     * solo mira el estado cada tanto. No bloquea la pantalla ni depende de que
     * el evento llegue mientras la app esta abierta.
     */
    private fun esperarConfirmacion(processId: Long) {
        esperas?.cancel()
        esperas = viewModelScope.launch {
            repeat(REINTENTOS) {
                delay(ESPERA_MS)
                try {
                    val proceso = getProcess(processId) ?: return@launch
                    _booking.update { it.copy(process = proceso) }
                    if (proceso.state == ReservationProcess.STATE_CONFIRMED ||
                        proceso.state == ReservationProcess.STATE_CANCELLED ||
                        proceso.state == ReservationProcess.STATE_FAILED ||
                        proceso.state == ReservationProcess.STATE_EXPIRED ||
                        proceso.state == ReservationProcess.STATE_INVALID
                    ) {
                        return@launch
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: ApiException) {
                    // Si en este instante no se puede saber, se vuelve a mirar.
                }
            }
        }
    }

    /** Cierra la espera: la pantalla ya no la necesita. */
    fun stopWaiting() {
        esperas?.cancel()
        esperas = null
    }

    // ----------------------------------------------------------- mis reservas

    fun loadMyReservations(page: Int = 0) {
        viewModelScope.launch {
            _myReservations.update { it.copy(loading = true, error = null) }
            try {
                val pagina = listMyReservations(page)
                _myReservations.update {
                    it.copy(
                        loading = false,
                        reservations = pagina.content,
                        page = pagina.page,
                        total = pagina.total,
                        hasMore = pagina.hasMore,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _myReservations.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    /** Cancela una reserva propia. */
    fun cancel(processId: Long, reason: String) {
        viewModelScope.launch {
            _myReservations.update { it.copy(loading = true, error = null, notice = null) }
            try {
                val proceso = cancelReservation(processId, reason)
                _myReservations.update {
                    it.copy(
                        loading = false,
                        reservations = it.reservations.map { r ->
                            if (r.processId == proceso.processId) proceso else r
                        },
                        notice = "Reserva cancelada.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _myReservations.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    fun clearNotice() =
        _myReservations.update { it.copy(notice = null) }

    private companion object {
        const val REINTENTOS = 20
        const val ESPERA_MS = 1_500L
    }
}
