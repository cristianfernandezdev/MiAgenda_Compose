package com.example.miagenda.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.datos.RepositoryProvider
import com.example.miagenda.modelo.Contacto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel de la pantalla de detalle de un contacto.
 * Mantiene el contacto actual, estado de carga y errores sobre [AgendaRepository].
 */
class DetalleContactoViewModel(
    private val repository: AgendaRepository
) : ViewModel() {

    private val _contacto = MutableStateFlow<Contacto?>(null)
    val contacto: StateFlow<Contacto?> = _contacto.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _operacionEnCurso = MutableStateFlow(false)
    val operacionEnCurso: StateFlow<Boolean> = _operacionEnCurso.asStateFlow()

    private var estaBorrando = false

    fun cargar(id: String, mensajeNoDisponible: String = "El contacto ya no está disponible.") {
        if (estaBorrando) return
        _cargando.value = true
        _error.value = null

        repository.obtenerPorId(id, object : AgendaRepository.CallbackContacto {
            override fun onExito(contacto: Contacto?) {
                _cargando.value = false
                _contacto.value = contacto
                if (contacto == null) {
                    _error.value = mensajeNoDisponible
                }
            }

            override fun onError(mensaje: String) {
                _cargando.value = false
                _error.value = mensaje
            }
        })
    }

    fun guardar(
        contactoEditado: Contacto,
        onGuardado: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (_operacionEnCurso.value || estaBorrando) return
        _operacionEnCurso.value = true
        _error.value = null

        repository.guardar(contactoEditado, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                _operacionEnCurso.value = false
                _contacto.value = contactoEditado
                onGuardado()
            }

            override fun onError(mensaje: String) {
                _operacionEnCurso.value = false
                _error.value = mensaje
                onError(mensaje)
            }
        })
    }

    fun borrar(
        contactoABorrar: Contacto? = _contacto.value,
        onBorrado: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val actual = contactoABorrar ?: return
        if (estaBorrando || _operacionEnCurso.value) return

        estaBorrando = true
        _operacionEnCurso.value = true
        _error.value = null

        repository.eliminar(actual.id, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                _operacionEnCurso.value = false
                onBorrado()
            }

            override fun onError(mensaje: String) {
                estaBorrando = false
                _operacionEnCurso.value = false
                _error.value = mensaje
                onError(mensaje)
            }
        })
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DetalleContactoViewModel(RepositoryProvider.get(appContext)) as T
                }
            }
        }
    }
}
