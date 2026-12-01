package com.example.miagenda.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.miagenda.R
import com.example.miagenda.databinding.ActivityMainBinding
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.compose.CabeceraAgenda
import com.example.miagenda.ui.theme.MiAgendaTheme
import com.example.miagenda.util.ActividadConLogs
import com.example.miagenda.util.Preferencias
import kotlinx.coroutines.launch

// Pantalla principal: muestra la lista de contactos con busqueda,
// filtro de favoritos, contador y menu de opciones.
class MainActivity : ActividadConLogs(), ContactoAdapter.OnContactoListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferencias: Preferencias
    private lateinit var adapter: ContactoAdapter

    private val viewModel: ContactosViewModel by viewModels {
        ContactosViewModel.factory(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        aplicarMargenesSistema(binding.mainRoot)

        preferencias = Preferencias(this)
        viewModel.cambiarOrden(preferencias.orden)

        adapter = ContactoAdapter(this)
        binding.contactList.layoutManager = LinearLayoutManager(this)
        binding.contactList.adapter = adapter

        binding.favoritesSwitch.isChecked = viewModel.soloFavoritos.value
        if (binding.searchInput.text.isNullOrEmpty() && viewModel.textoBusqueda.value.isNotEmpty()) {
            binding.searchInput.setText(viewModel.textoBusqueda.value)
        }

        binding.favoritesSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.cambiarSoloFavoritos(isChecked)
        }

        binding.searchButton.setOnClickListener {
            viewModel.buscar(binding.searchInput.text.toString())
        }

        binding.retryButton.setOnClickListener {
            viewModel.cargarContactos()
        }

        binding.addButton.setOnClickListener {
            abrirActividad(ContactoFormActivity::class.java, null)
        }

        configurarCabeceraCompose()
        observarEstado()
    }

    private fun configurarCabeceraCompose() {
        binding.composeHeader.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        binding.composeHeader.setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val total = (state as? ContactosUiState.Success)?.contactos?.size ?: 0
            MiAgendaTheme {
                CabeceraAgenda(total = total)
            }
        }
    }

    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        when (state) {
                            is ContactosUiState.Loading -> {
                                binding.loading.visibility = View.VISIBLE
                                binding.errorPanel.visibility = View.GONE
                                binding.emptyState.visibility = View.GONE
                            }

                            is ContactosUiState.Error -> {
                                binding.loading.visibility = View.GONE
                                binding.errorPanel.visibility = View.VISIBLE
                                binding.errorText.text = state.mensaje
                                adapter.mostrar(emptyList())
                                binding.counter.text = getString(R.string.counter, 0, 0)
                                binding.emptyState.visibility = View.GONE
                            }

                            is ContactosUiState.Success -> {
                                binding.loading.visibility = View.GONE
                                binding.errorPanel.visibility = View.GONE
                                adapter.mostrar(state.contactos)
                                binding.counter.text = getString(
                                    R.string.counter,
                                    state.contactos.size,
                                    state.totalSinFiltro
                                )
                                binding.emptyState.visibility =
                                    if (state.contactos.isEmpty()) View.VISIBLE else View.GONE
                            }
                        }
                    }
                }
                launch {
                    viewModel.mensajeAccion.collect { mensaje ->
                        if (mensaje != null) {
                            Toast.makeText(this@MainActivity, mensaje, Toast.LENGTH_LONG).show()
                            viewModel.limpiarMensajeAccion()
                        }
                    }
                }
            }
        }
    }

    // Click normal: abrir detalle del contacto
    override fun onContactoClick(contacto: Contacto) {
        abrirActividad(ContactoDetalleActivity::class.java, contacto.id)
    }

    // Click largo: mostrar menu popup
    override fun onContactoLongClick(contacto: Contacto, vista: View) {
        mostrarMenuPopup(contacto, vista)
    }

    override fun onResume() {
        super.onResume()
        viewModel.cambiarOrden(preferencias.orden)
        viewModel.cargarContactos()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.order_name -> {
                preferencias.orden = "nombre"
                viewModel.cambiarOrden("nombre")
                true
            }
            R.id.order_category -> {
                preferencias.orden = "categoria"
                viewModel.cambiarOrden("categoria")
                true
            }
            R.id.settings -> {
                abrirActividad(AjustesActivity::class.java, null)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun abrirActividad(clase: Class<*>, contactoId: String?) {
        val intent = Intent(this, clase)
        if (contactoId != null) {
            intent.putExtra("contacto_id", contactoId)
        }
        startActivity(intent)
    }

    private fun mostrarMenuPopup(contacto: Contacto, anchor: View) {
        val popup = PopupMenu(this, anchor)
        menuInflater.inflate(R.menu.contact_menu, popup.menu)

        popup.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == R.id.edit_contact) {
                abrirActividad(ContactoFormActivity::class.java, contacto.id)
            }
            if (menuItem.itemId == R.id.delete_contact) {
                confirmarEliminacion(contacto)
            }
            true
        }

        popup.show()
    }

    private fun confirmarEliminacion(contacto: Contacto) {
        if (preferencias.confirmar) {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, contacto.nombre))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewModel.eliminarContacto(contacto.id)
                }
                .show()
        } else {
            viewModel.eliminarContacto(contacto.id)
        }
    }
}
