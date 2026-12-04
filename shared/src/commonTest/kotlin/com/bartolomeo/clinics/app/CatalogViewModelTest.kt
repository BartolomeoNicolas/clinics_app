package com.bartolomeo.clinics.app

import com.bartolomeo.clinics.app.application.usecase.GetProfessionalUseCase
import com.bartolomeo.clinics.app.application.usecase.SearchProfessionalsUseCase
import com.bartolomeo.clinics.app.domain.error.AppError
import com.bartolomeo.clinics.app.infrastructure.network.ApiException
import com.bartolomeo.clinics.app.ui.catalog.CatalogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * El ViewModel del catálogo.
 *
 * <p>Se prueba contra el catálogo de mentira: sin HTTP, sin servidor y sin
 * emulador. Lo que se comprueba es el estado de la pantalla y lo que se le pide
 * al puerto.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    /**
     * El ViewModel lanza su corrutina en `viewModelScope`, que es el hilo
     * principal: en una prueba el hilo principal no existe y hay que poner uno
     * virtual. El planificador es el de la prueba, asi que los retardos del
     * ViewModel no son reales.
     */
    private fun pruebaDeViewModel(bloque: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            bloque()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun viewModel(
        api: FakeCatalogApi = FakeCatalogApi(),
    ): Pair<CatalogViewModel, FakeCatalogApi> {
        val catalogo = SearchProfessionalsUseCase(api)
        return CatalogViewModel(
            searchProfessionals = catalogo,
            getProfessional = GetProfessionalUseCase(api),
        ) to api
    }

    @Test
    fun alCargarElCatalogoTraeLasEspecialidadesYBusca() = pruebaDeViewModel {
        val (viewModel, api) = viewModel()

        viewModel.loadCatalog()
        advanceUntilIdle()

        assertEquals(1, api.busquedas)
        assertEquals(listOf(FakeCatalogApi.CATEGORIA), viewModel.state.value.categories)
        assertEquals(listOf(FakeCatalogApi.PROFESIONAL), viewModel.state.value.results)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun losFiltrosLleganAlPuerto() = pruebaDeViewModel {
        val (viewModel, api) = viewModel()

        viewModel.onNameChange("  Romina  ")
        viewModel.onCategoryChange(107)
        viewModel.onEnabledChange(true)
        viewModel.onAvailableOnChange("2026-12-08")
        viewModel.search()
        advanceUntilIdle()

        val filtro = api.ultimoFiltro
        assertNotNull(filtro)
        assertEquals("Romina", filtro.name)
        assertEquals(107, filtro.categoryId)
        assertEquals(true, filtro.enabled)
        assertEquals("2026-12-08", filtro.availableOn)
    }

    @Test
    fun unErrorDelPuertoQuedaEnElEstado() = pruebaDeViewModel {
        val api = FakeCatalogApi()
        val (viewModel, _) = viewModel(api)

        api.error = ApiException(AppError.Connectivity(timedOut = false))
        viewModel.loadCatalog()
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.results.isEmpty())
    }

    @Test
    fun laFichaTraeElProfesionalYSuAgenda() = pruebaDeViewModel {
        val (viewModel, _) = viewModel()

        viewModel.loadDetail(218)
        advanceUntilIdle()

        val detalle = viewModel.detail.value
        assertNotNull(detalle)
        assertEquals(218L, detalle.professional.id)
        assertEquals(1, detalle.schedules.size)
        assertEquals("TUESDAY", detalle.schedules.first().dayOfWeek)
    }

    @Test
    fun unProfesionalQueNoEstaEsUn404() = pruebaDeViewModel {
        val (viewModel, _) = viewModel()

        viewModel.loadDetail(999)
        advanceUntilIdle()

        assertNull(viewModel.detail.value)
        val error = viewModel.detailError.value
        assertTrue(error is AppError.Backend, "esperaba un error de backend y hubo $error")
        assertEquals(404, (error as AppError.Backend).status)
    }

    @Test
    fun elEstadoDeSincronizacionDiceSiLaCopiaEstaAlDia() = pruebaDeViewModel {
        val (viewModel, api) = viewModel()

        viewModel.loadSyncStatus()
        advanceUntilIdle()

        assertEquals(1, api.cargasDeEstado)
        val estado = viewModel.syncStatus.value
        assertNotNull(estado)
        assertTrue(estado.alDia)
        assertEquals(42L, estado.localVersion)
    }
}
