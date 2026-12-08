package com.example.miagenda

import com.example.miagenda.fakes.AgendaEnMemoria
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.ContactosUiState
import com.example.miagenda.ui.ContactosViewModel
import com.example.miagenda.ui.DetalleContactoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Tests de la operacion "eliminar un contacto", desde la lista y desde el detalle.
class EliminarContactoTest {

    private val ana = Contacto(id = "id-ana", nombre = "Ana Pérez", telefono = "600111222")
    private val luis = Contacto(id = "id-luis", nombre = "Luis Gómez", telefono = "600333444")

    private fun listaActual(vm: ContactosViewModel): List<Contacto> {
        val estado = vm.uiState.value
        assertTrue("Se esperaba Success y llego $estado", estado is ContactosUiState.Success)
        return (estado as ContactosUiState.Success).contactos
    }

    @Test
    fun eliminarDesdeLaLista_elContactoDesapareceYLaListaSeRecarga() {
        val repo = AgendaEnMemoria(listOf(ana, luis))
        val lista = ContactosViewModel(repo)
        lista.cargarContactos()
        assertEquals(2, listaActual(lista).size)

        lista.eliminarContacto(ana.id)

        assertEquals(listOf(ana.id), repo.eliminados)
        assertEquals(listOf("Luis Gómez"), listaActual(lista).map { it.nombre })
        assertNull(lista.mensajeAccion.value)
    }

    @Test
    fun eliminarDesdeElDetalle_borraUnaSolaVezYAvisaParaVolver() {
        val repo = AgendaEnMemoria(listOf(ana, luis))
        val detalle = DetalleContactoViewModel(repo)
        detalle.cargar(ana.id)
        assertEquals(ana, detalle.contacto.value)

        var vecesBorrado = 0
        detalle.borrar(onBorrado = { vecesBorrado++ })
        // Un segundo toque en "Borrar" no lanza otra peticion
        detalle.borrar(onBorrado = { vecesBorrado++ })

        assertEquals(1, vecesBorrado)
        assertEquals(listOf(ana.id), repo.eliminados)
        assertEquals(listOf(luis), repo.todos())
        assertFalse(detalle.operacionEnCurso.value)
    }

    @Test
    fun eliminarConErrorDelServidor_laListaSeMantieneYSeMuestraElMensaje() {
        val repo = AgendaEnMemoria(listOf(ana, luis))
        repo.errorAlEliminar = "Error del servidor."
        val lista = ContactosViewModel(repo)
        lista.cargarContactos()

        lista.eliminarContacto(ana.id)

        assertTrue(repo.eliminados.isEmpty())
        assertEquals(listOf("Ana Pérez", "Luis Gómez"), listaActual(lista).map { it.nombre })
        assertEquals("Error del servidor.", lista.mensajeAccion.value)
    }

    @Test
    fun eliminarContactoQueYaNoExiste_avisaDeQueNoEstaDisponible() {
        val repo = AgendaEnMemoria(listOf(luis))
        val lista = ContactosViewModel(repo)
        lista.cargarContactos()

        lista.eliminarContacto(ana.id)

        assertEquals(AgendaEnMemoria.CONTACTO_NO_DISPONIBLE, lista.mensajeAccion.value)
        assertEquals(listOf("Luis Gómez"), listaActual(lista).map { it.nombre })
    }
}
