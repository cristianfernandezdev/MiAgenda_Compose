package com.example.miagenda.fakes

import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.modelo.Contacto
import java.util.UUID

/**
 * Repositorio falso en memoria que imita el comportamiento de la API REST:
 * - guardar() con id vacio crea el contacto y le asigna un UUID (como el POST del servidor).
 * - guardar() con id existente lo actualiza (PUT).
 * - eliminar() de un id que no existe devuelve error (como el 404 de la API).
 * Los callbacks se llaman de forma sincrona, asi los tests no necesitan hilos ni esperas.
 */
class AgendaEnMemoria(iniciales: List<Contacto> = emptyList()) : AgendaRepository {

    private val contactos = iniciales.toMutableList()

    /** Si no es null, la siguiente operacion de guardar falla con este mensaje. */
    var errorAlGuardar: String? = null

    /** Si no es null, la siguiente operacion de eliminar falla con este mensaje. */
    var errorAlEliminar: String? = null

    /** Ids que se han pedido eliminar con exito, en orden. */
    val eliminados = mutableListOf<String>()

    /** Contactos que han llegado a guardar(), tal y como los envio la app. */
    val recibidosEnGuardar = mutableListOf<Contacto>()

    fun todos(): List<Contacto> = contactos.toList()

    override fun obtenerTodos(callback: AgendaRepository.CallbackLista) {
        callback.onExito(todos())
    }

    override fun buscar(texto: String, callback: AgendaRepository.CallbackLista) {
        callback.onExito(contactos.filter { it.nombre.contains(texto, ignoreCase = true) })
    }

    override fun obtenerPorId(id: String, callback: AgendaRepository.CallbackContacto) {
        callback.onExito(contactos.find { it.id == id })
    }

    override fun guardar(contacto: Contacto, callback: AgendaRepository.CallbackSimple) {
        recibidosEnGuardar.add(contacto)
        val error = errorAlGuardar
        if (error != null) {
            errorAlGuardar = null
            callback.onError(error)
            return
        }
        if (contacto.id.isEmpty()) {
            contactos.add(contacto.copy(id = UUID.randomUUID().toString()))
        } else {
            val posicion = contactos.indexOfFirst { it.id == contacto.id }
            if (posicion == -1) {
                callback.onError(CONTACTO_NO_DISPONIBLE)
                return
            }
            contactos[posicion] = contacto
        }
        callback.onExito()
    }

    override fun eliminar(id: String, callback: AgendaRepository.CallbackSimple) {
        val error = errorAlEliminar
        if (error != null) {
            errorAlEliminar = null
            callback.onError(error)
            return
        }
        if (!contactos.removeIf { it.id == id }) {
            callback.onError(CONTACTO_NO_DISPONIBLE)
            return
        }
        eliminados.add(id)
        callback.onExito()
    }

    companion object {
        const val CONTACTO_NO_DISPONIBLE = "El contacto ya no está disponible."
    }
}
