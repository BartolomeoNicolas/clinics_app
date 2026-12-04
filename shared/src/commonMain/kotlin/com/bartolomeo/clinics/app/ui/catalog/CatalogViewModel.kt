package com.bartolomeo.clinics.app.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bartolomeo.clinics.app.application.usecase.GetProfessionalUseCase
import com.bartolomeo.clinics.app.application.usecase.ProfessionalDetail
import com.bartolomeo.clinics.app.application.usecase.SearchProfessionalsUseCase
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.domain.model.Professional
import com.bartolomeo.clinics.app.domain.model.ProfessionalCategory
import com.bartolomeo.clinics.app.domain.model.ProfessionalFilter
import com.bartolomeo.clinics.app.domain.model.SyncStatus
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lo que se escribe en los filtros de la búsqueda.
 *
 * <p>Vive en el ViewModel y no en la pantalla porque ahi esta la unica copia:
 * girar el telefono o volver de la ficha del profesional no pierde lo escrito.
 */
data class CatalogFilters(
    val name: String = "",
    val categoryId: Long? = null,
    /** Null es "todos": el filtro por estado habilitado tiene tres estados. */
    val enabled: Boolean? = null,
    val availableOn: String = "",
)

data class CatalogUiState(
    val loading: Boolean = false,
    val results: List<Professional> = emptyList(),
    val categories: List<ProfessionalCategory> = emptyList(),
    val filters: CatalogFilters = CatalogFilters(),
    val page: Int = 0,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val error: AppError? = null,
)

/**
 * La búsqueda de profesionales sobre la copia local del catálogo.
 *
 * <p>Es el mismo ViewModel que usan la lista y la ficha: la ficha pide el
 * profesional y su agenda al mismo servicio, así que el cliente del catálogo vive
 * una sola vez.
 */
class CatalogViewModel(
    private val searchProfessionals: SearchProfessionalsUseCase,
    private val getProfessional: GetProfessionalUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    private val _detail = MutableStateFlow<ProfessionalDetail?>(null)
    val detail: StateFlow<ProfessionalDetail?> = _detail.asStateFlow()

    private val _detailLoading = MutableStateFlow(false)
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    private val _detailError = MutableStateFlow<AppError?>(null)
    val detailError: StateFlow<AppError?> = _detailError.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncStatus?>(null)
    val syncStatus: StateFlow<SyncStatus?> = _syncStatus.asStateFlow()

    private val _syncLoading = MutableStateFlow(false)
    val syncLoading: StateFlow<Boolean> = _syncLoading.asStateFlow()

    private val _syncError = MutableStateFlow<AppError?>(null)
    val syncError: StateFlow<AppError?> = _syncError.asStateFlow()

    /**
     * Carga el catálogo: las especialidades y la primera página.
     *
     * <p>Lo llama la pantalla cuando aparece y no el constructor del ViewModel: el
     * ViewModel se crea al abrir la app, antes de que haya sesion, y buscar
     * sin token es un 401 que queda en pantalla.
     */
    fun loadCatalog() {
        loadCategories()
        search()
    }

    fun onNameChange(value: String) =
        _state.update { it.copy(filters = it.filters.copy(name = value)) }

    fun onCategoryChange(categoryId: Long?) =
        _state.update { it.copy(filters = it.filters.copy(categoryId = categoryId)) }

    fun onEnabledChange(enabled: Boolean?) =
        _state.update { it.copy(filters = it.filters.copy(enabled = enabled)) }

    fun onAvailableOnChange(value: String) =
        _state.update { it.copy(filters = it.filters.copy(availableOn = value)) }

    /** Busca con los filtros actuales. */
    fun search(page: Int = 0) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val filtro = _state.value.filters.toFilter(page)
                val resultado = searchProfessionals(filtro)
                _state.update {
                    it.copy(
                        loading = false,
                        results = resultado.items,
                        page = resultado.page,
                        totalElements = resultado.totalElements,
                        totalPages = resultado.totalPages,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.error) }
            }
        }
    }

    /** La siguiente página, si hay. */
    fun nextPage() {
        val actual = _state.value
        if (actual.page + 1 < actual.totalPages) {
            search(actual.page + 1)
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categorias = searchProfessionals.categories()
                _state.update { it.copy(categories = categorias) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: ApiException) {
                // Las especialidades son solo un filtro: si no se pueden cargar, la
                // busqueda sigue sirviendo sin ese filtro.
            }
        }
    }

    /** El estado de la copia local del catálogo. */
    fun loadSyncStatus() {
        viewModelScope.launch {
            _syncLoading.value = true
            _syncError.value = null
            try {
                _syncStatus.value = searchProfessionals.syncStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _syncError.value = e.error
            } finally {
                _syncLoading.value = false
            }
        }
    }

    /** La ficha del profesional: sus datos y su agenda semanal. */
    fun loadDetail(professionalId: Long) {
        viewModelScope.launch {
            _detailLoading.value = true
            _detailError.value = null
            try {
                _detail.value = getProfessional(professionalId)
                if (_detail.value == null) {
                    // No esta en la copia local: es un 404, no un problema de red.
                    _detailError.value = AppError.Backend(status = 404, code = "not-found")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _detailError.value = e.error
            } finally {
                _detailLoading.value = false
            }
        }
    }

    private fun CatalogFilters.toFilter(page: Int) = ProfessionalFilter(
        name = name,
        categoryId = categoryId,
        enabled = enabled,
        availableOn = availableOn,
        page = page,
    )
}
