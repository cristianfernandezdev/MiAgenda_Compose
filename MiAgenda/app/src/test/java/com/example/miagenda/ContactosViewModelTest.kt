package com.example.miagenda

import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.ContactosUiState
import com.example.miagenda.ui.ContactosViewModel
import com.example.miagenda.ui.DetalleContactoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactosViewModelTest {

    private class FakeAgendaRepository(
        private var contactos: List<Contacto> = emptyList(),
        private var errorMensaje: String? = null
    ) : AgendaRepository {
        var ultimoGuardado: Contacto? = null
        var ultimoEliminadoId: String? = null

        override fun obtenerTodos(callback: AgendaRepository.CallbackLista) {
            val err = errorMensaje
            if (err != null) callback.onError(err) else callback.onExito(contactos)
        }

        override fun buscar(texto: String, callback: AgendaRepository.CallbackLista) {
            val err = errorMensaje
            if (err != null) {
                callback.onError(err)
            } else {
                callback.onExito(contactos.filter { it.nombre.contains(texto, ignoreCase = true) })
            }
        }

        override fun obtenerPorId(id: String, callback: AgendaRepository.CallbackContacto) {
            val err = errorMensaje
            if (err != null) {
                callback.onError(err)
            } else {
                callback.onExito(contactos.find { it.id == id })
            }
        }

        override fun guardar(contacto: Contacto, callback: AgendaRepository.CallbackSimple) {
            val err = errorMensaje
            if (err != null) {
                callback.onError(err)
            } else {
                ultimoGuardado = contacto
                contactos = contactos.filterNot { it.id == contacto.id } + contacto
                callback.onExito()
            }
        }

        override fun eliminar(id: String, callback: AgendaRepository.CallbackSimple) {
            val err = errorMensaje
            if (err != null) {
                callback.onError(err)
            } else {
                ultimoEliminadoId = id
                contactos = contactos.filterNot { it.id == id }
                callback.onExito()
            }
        }
    }

    @Test
    fun cargarContactos_filtraFavoritosYOrdenaPorNombre() {
        val repo = FakeAgendaRepository(
            listOf(
                Contacto(id = "2", nombre = "Luis", telefono = "600222333", favorito = false),
                Contacto(id = "1", nombre = "Ana", telefono = "600111222", favorito = true)
            )
        )
        val vm = ContactosViewModel(repo)

        vm.cargarContactos()
        val inicial = vm.uiState.value as ContactosUiState.Success
        assertEquals(listOf("Ana", "Luis"), inicial.contactos.map { it.nombre })
        assertEquals(2, inicial.totalSinFiltro)

        vm.cambiarSoloFavoritos(true)
        val soloFavs = vm.uiState.value as ContactosUiState.Success
        assertEquals(listOf("Ana"), soloFavs.contactos.map { it.nombre })
        assertEquals(2, soloFavs.totalSinFiltro)
    }

    @Test
    fun cargarContactos_conError_exponeEstadoError() {
        val repo = FakeAgendaRepository(errorMensaje = "Sin conexion")
        val vm = ContactosViewModel(repo)

        vm.cargarContactos()
        val state = vm.uiState.value
        assertTrue(state is ContactosUiState.Error)
        assertEquals("Sin conexion", (state as ContactosUiState.Error).mensaje)
    }

    @Test
    fun detalleViewModel_cargaYGuardaContacto() {
        val ana = Contacto(id = "1", nombre = "Ana", telefono = "600111222")
        val repo = FakeAgendaRepository(listOf(ana))
        val vm = DetalleContactoViewModel(repo)

        vm.cargar("1")
        assertEquals(ana, vm.contacto.value)

        val editada = ana.copy(nombre = "Ana Maria")
        var guardadoOk = false
        vm.guardar(editada, onGuardado = { guardadoOk = true })

        assertTrue(guardadoOk)
        assertEquals(editada, vm.contacto.value)
        assertEquals(editada, repo.ultimoGuardado)
    }
}
