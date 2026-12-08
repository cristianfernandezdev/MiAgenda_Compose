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

// Tests de la operacion "crear un contacto".
// Usan los ViewModels reales con un repositorio en memoria, sin red ni emulador,
// por eso se pueden ejecutar en la integracion continua con ./gradlew testDebugUnitTest.
class CrearContactoTest {

    private fun listaActual(vm: ContactosViewModel): List<Contacto> {
        val estado = vm.uiState.value
        assertTrue("Se esperaba Success y llego $estado", estado is ContactosUiState.Success)
        return (estado as ContactosUiState.Success).contactos
    }

    @Test
    fun crearContacto_seGuardaConIdNuevoYApareceEnLaLista() {
        val repo = AgendaEnMemoria()
        val detalle = DetalleContactoViewModel(repo)
        val lista = ContactosViewModel(repo)
        val nuevo = Contacto(
            nombre = "Ana Pérez",
            telefono = "600111222",
            email = "ana@mail.com",
            categoria = "Familia",
            favorito = true
        )

        var guardado = false
        detalle.guardar(nuevo, onGuardado = { guardado = true })

        // La app envia el contacto con id vacio: es la señal de "crear" (POST en la API)
        assertTrue(guardado)
        assertEquals("", repo.recibidosEnGuardar.single().id)

        // El repositorio le ha asignado un id y conserva todos los datos
        val creado = repo.todos().single()
        assertTrue(creado.id.isNotEmpty())
        assertEquals(nuevo.copy(id = creado.id), creado)

        // Al recargar la lista, el contacto nuevo aparece
        lista.cargarContactos()
        assertEquals(listOf("Ana Pérez"), listaActual(lista).map { it.nombre })
    }

    @Test
    fun crearVariosContactos_laListaLosMuestraOrdenadosPorNombre() {
        val repo = AgendaEnMemoria()
        val lista = ContactosViewModel(repo)

        DetalleContactoViewModel(repo).guardar(Contacto(nombre = "Luis Gómez", telefono = "600333444"))
        DetalleContactoViewModel(repo).guardar(Contacto(nombre = "Ana Pérez", telefono = "600111222"))
        DetalleContactoViewModel(repo).guardar(Contacto(nombre = "Marta Ruiz", telefono = "600555666"))

        lista.cargarContactos()
        val nombres = listaActual(lista).map { it.nombre }
        assertEquals(listOf("Ana Pérez", "Luis Gómez", "Marta Ruiz"), nombres)

        // Cada contacto creado tiene su propio id
        assertEquals(3, repo.todos().map { it.id }.toSet().size)
    }

    @Test
    fun crearContacto_siFallaElServidor_noSeCreaYSeMuestraElError() {
        val repo = AgendaEnMemoria()
        repo.errorAlGuardar = "No se puede conectar."
        val detalle = DetalleContactoViewModel(repo)

        var guardado = false
        var errorRecibido: String? = null
        detalle.guardar(
            Contacto(nombre = "Ana Pérez", telefono = "600111222"),
            onGuardado = { guardado = true },
            onError = { errorRecibido = it }
        )

        assertFalse(guardado)
        assertEquals("No se puede conectar.", errorRecibido)
        assertEquals("No se puede conectar.", detalle.error.value)
        assertFalse(detalle.operacionEnCurso.value)
        assertTrue(repo.todos().isEmpty())
        assertNull(detalle.contacto.value)
    }
}
