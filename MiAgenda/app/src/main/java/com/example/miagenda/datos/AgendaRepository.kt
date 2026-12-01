package com.example.miagenda.datos

import com.example.miagenda.modelo.Contacto

// Interfaz que define las operaciones de la agenda.
// Ninguna Activity usa SQL ni red directamente, solo esta interfaz.
interface AgendaRepository {

    // Callback para cuando se recibe una lista de contactos
    interface CallbackLista {
        fun onExito(lista: List<Contacto>)
        fun onError(mensaje: String)
    }

    // Callback para cuando se recibe un solo contacto (puede ser null)
    interface CallbackContacto {
        fun onExito(contacto: Contacto?)
        fun onError(mensaje: String)
    }

    // Callback para operaciones sin resultado (guardar, eliminar)
    interface CallbackSimple {
        fun onExito()
        fun onError(mensaje: String)
    }

    // Obtener todos los contactos
    fun obtenerTodos(callback: CallbackLista)

    // Buscar contactos por texto
    fun buscar(texto: String, callback: CallbackLista)

    // Obtener un contacto por su id
    fun obtenerPorId(id: String, callback: CallbackContacto)

    // Guardar un contacto (crear si id vacio, actualizar si tiene id)
    fun guardar(contacto: Contacto, callback: CallbackSimple)

    // Eliminar un contacto por su id
    fun eliminar(id: String, callback: CallbackSimple)
}
