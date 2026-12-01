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
import java.text.Collator
import java.util.Locale

sealed interface ContactosUiState {
    data object Loading : ContactosUiState
    data class Success(
        val contactos: List<Contacto>,
        val totalSinFiltro: Int = contactos.size
    ) : ContactosUiState
    data class Error(val mensaje: String) : ContactosUiState
}

/**
 * ViewModel de la pantalla principal de contactos.
 * Expone el estado de la lista mediante [StateFlow] delegando la persistencia en [AgendaRepository].
 */
class ContactosViewModel(
    private val repository: AgendaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ContactosUiState>(ContactosUiState.Loading)
    val uiState: StateFlow<ContactosUiState> = _uiState.asStateFlow()

    private val _textoBusqueda = MutableStateFlow("")
    val textoBusqueda: StateFlow<String> = _textoBusqueda.asStateFlow()

    private val _soloFavoritos = MutableStateFlow(false)
    val soloFavoritos: StateFlow<Boolean> = _soloFavoritos.asStateFlow()

    private val _orden = MutableStateFlow("nombre")
    val orden: StateFlow<String> = _orden.asStateFlow()

    private val _mensajeAccion = MutableStateFlow<String?>(null)
    val mensajeAccion: StateFlow<String?> = _mensajeAccion.asStateFlow()

    private var listaCruda: List<Contacto> = emptyList()
    private var hayDatosCargados = false
    private var generacion = 0
    private var estaBorrando = false

    fun cargarContactos() {
        generacion += 1
        val miGeneracion = generacion
        _uiState.value = ContactosUiState.Loading

        val callback = object : AgendaRepository.CallbackLista {
            override fun onExito(lista: List<Contacto>) {
                if (miGeneracion != generacion) return
                listaCruda = lista
                hayDatosCargados = true
                publicarFiltrados()
            }

            override fun onError(mensaje: String) {
                if (miGeneracion != generacion) return
                listaCruda = emptyList()
                hayDatosCargados = false
                _uiState.value = ContactosUiState.Error(mensaje)
            }
        }

        val consulta = _textoBusqueda.value
        if (consulta.isEmpty()) {
            repository.obtenerTodos(callback)
        } else {
            repository.buscar(consulta, callback)
        }
    }

    fun buscar(texto: String) {
        _textoBusqueda.value = texto.trim()
        cargarContactos()
    }

    fun cambiarSoloFavoritos(soloFavoritos: Boolean) {
        if (_soloFavoritos.value == soloFavoritos && hayDatosCargados) return
        _soloFavoritos.value = soloFavoritos
        if (hayDatosCargados) {
            publicarFiltrados()
        }
    }

    fun cambiarOrden(nuevoOrden: String) {
        if (_orden.value == nuevoOrden && hayDatosCargados) return
        _orden.value = nuevoOrden
        if (hayDatosCargados) {
            publicarFiltrados()
        }
    }

    fun eliminarContacto(contactoId: String) {
        if (estaBorrando) return
        estaBorrando = true
        _uiState.value = ContactosUiState.Loading

        repository.eliminar(contactoId, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                estaBorrando = false
                cargarContactos()
            }

            override fun onError(mensaje: String) {
                estaBorrando = false
                if (hayDatosCargados) {
                    publicarFiltrados()
                } else {
                    _uiState.value = ContactosUiState.Error(mensaje)
                }
                _mensajeAccion.value = mensaje
            }
        })
    }

    fun limpiarMensajeAccion() {
        _mensajeAccion.value = null
    }

    private fun publicarFiltrados() {
        val collator = Collator.getInstance(Locale.forLanguageTag("es"))
        val filtrados = listaCruda
            .filter { !_soloFavoritos.value || it.favorito }
            .sortedWith { a, b ->
                if (_orden.value == "categoria") {
                    val porCategoria = collator.compare(a.categoria, b.categoria)
                    if (porCategoria != 0) porCategoria else collator.compare(a.nombre, b.nombre)
                } else {
                    collator.compare(a.nombre, b.nombre)
                }
            }

        _uiState.value = ContactosUiState.Success(
            contactos = filtrados,
            totalSinFiltro = listaCruda.size
        )
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ContactosViewModel(RepositoryProvider.get(appContext)) as T
                }
            }
        }
    }
}
