package com.example.miagenda.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.miagenda.R
import com.example.miagenda.databinding.ActivityMainBinding
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.compose.ContactosRoute
import com.example.miagenda.ui.theme.MiAgendaTheme
import com.example.miagenda.util.ActividadConLogs
import com.example.miagenda.util.Preferencias
import kotlinx.coroutines.launch

// Pantalla principal: muestra la lista de contactos con busqueda,
// filtro de favoritos y menu de opciones usando ComposeView.
class MainActivity : ActividadConLogs() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferencias: Preferencias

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

        binding.addButton.setOnClickListener {
            abrirActividad(ContactoFormActivity::class.java, null)
        }

        configurarListaCompose()
        observarMensajes()
    }

    private fun configurarListaCompose() {
        binding.composeList.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        binding.composeList.setContent {
            MiAgendaTheme {
                ContactosRoute(
                    viewModel = viewModel,
                    onContactoClick = { contacto ->
                        abrirActividad(ContactoDetalleActivity::class.java, contacto.id)
                    },
                    onContactoLongClick = { contacto ->
                        mostrarOpcionesContacto(contacto)
                    }
                )
            }
        }
    }

    private fun observarMensajes() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.mensajeAccion.collect { mensaje ->
                    if (mensaje != null) {
                        Toast.makeText(this@MainActivity, mensaje, Toast.LENGTH_LONG).show()
                        viewModel.limpiarMensajeAccion()
                    }
                }
            }
        }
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

    private fun mostrarOpcionesContacto(contacto: Contacto) {
        val opciones = arrayOf(
            getString(R.string.edit),
            getString(R.string.delete)
        )
        AlertDialog.Builder(this)
            .setTitle(contacto.nombre)
            .setItems(opciones) { _, which ->
                when (which) {
                    0 -> abrirActividad(ContactoFormActivity::class.java, contacto.id)
                    1 -> confirmarEliminacion(contacto)
                }
            }
            .show()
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
