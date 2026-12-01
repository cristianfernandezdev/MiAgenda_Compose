package com.example.miagenda.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.miagenda.R
import com.example.miagenda.databinding.ActivityContactoDetalleBinding
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.util.ActividadConLogs
import kotlinx.coroutines.launch

// Pantalla de detalle: muestra todos los datos de un contacto
// y las acciones: Llamar, Enviar correo, Editar, Eliminar.
class ContactoDetalleActivity : ActividadConLogs() {

    private lateinit var binding: ActivityContactoDetalleBinding

    private val viewModel: DetalleContactoViewModel by viewModels {
        DetalleContactoViewModel.factory(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactoDetalleBinding.inflate(layoutInflater)
        setContentView(binding.root)
        aplicarMargenesSistema(binding.detailRoot)

        val contactoId = intent.getStringExtra("contacto_id") ?: ""

        binding.detailRetry.setOnClickListener {
            viewModel.cargar(contactoId, getString(R.string.missing_contact))
        }

        binding.callButton.setOnClickListener {
            val actual = viewModel.contacto.value ?: return@setOnClickListener
            val intentDial = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", actual.telefono, null))
            abrirAppExterna(intentDial, R.string.no_dialer)
        }

        binding.emailButton.setOnClickListener {
            val actual = viewModel.contacto.value ?: return@setOnClickListener
            val email = actual.email ?: return@setOnClickListener
            val intentMail = Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
            abrirAppExterna(intentMail, R.string.no_email_app)
        }

        binding.editButton.setOnClickListener {
            val actual = viewModel.contacto.value ?: return@setOnClickListener
            val intentEdit = Intent(this, ContactoFormActivity::class.java)
            intentEdit.putExtra("contacto_id", actual.id)
            startActivity(intentEdit)
        }

        binding.deleteButton.setOnClickListener {
            val actual = viewModel.contacto.value ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, actual.nombre))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewModel.borrar(
                        contactoABorrar = actual,
                        onBorrado = { finish() }
                    )
                }
                .show()
        }

        observarEstado()
    }

    private fun observarEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.contacto.collect { contacto ->
                        mostrarDatos(contacto)
                        actualizarBotones(
                            contacto = contacto,
                            ocupado = viewModel.cargando.value || viewModel.operacionEnCurso.value
                        )
                    }
                }
                launch {
                    viewModel.cargando.collect { cargando ->
                        val ocupado = cargando || viewModel.operacionEnCurso.value
                        binding.detailLoading.visibility = if (ocupado) View.VISIBLE else View.GONE
                        actualizarBotones(viewModel.contacto.value, ocupado)
                    }
                }
                launch {
                    viewModel.operacionEnCurso.collect { enCurso ->
                        val ocupado = enCurso || viewModel.cargando.value
                        binding.detailLoading.visibility = if (ocupado) View.VISIBLE else View.GONE
                        actualizarBotones(viewModel.contacto.value, ocupado)
                    }
                }
                launch {
                    viewModel.error.collect { mensaje ->
                        binding.detailError.text = mensaje ?: ""
                        binding.detailRetry.visibility =
                            if (mensaje != null) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun mostrarDatos(contacto: Contacto?) {
        if (contacto == null) return
        binding.detailName.text = contacto.nombre
        binding.detailPhone.text = getString(R.string.detail_phone_text, contacto.telefono)
        val emailMostrar = contacto.email ?: getString(R.string.not_specified)
        binding.detailEmail.text = getString(R.string.detail_email_text, emailMostrar)
        binding.detailCategory.text = getString(R.string.detail_category_text, contacto.categoria)
        binding.detailFavorite.setText(
            if (contacto.favorito) R.string.is_favorite else R.string.not_favorite
        )
        val notasMostrar = contacto.notas ?: getString(R.string.not_specified)
        binding.detailNotes.text = getString(R.string.detail_notes_text, notasMostrar)
    }

    private fun actualizarBotones(contacto: Contacto?, ocupado: Boolean) {
        val activo = !ocupado && contacto != null
        binding.callButton.isEnabled = activo
        binding.editButton.isEnabled = activo
        binding.deleteButton.isEnabled = activo
        val tieneEmail = !contacto?.email.isNullOrBlank()
        binding.emailButton.isEnabled = activo && tieneEmail
    }

    override fun onResume() {
        super.onResume()
        val contactoId = intent.getStringExtra("contacto_id") ?: ""
        viewModel.cargar(contactoId, getString(R.string.missing_contact))
    }

    private fun abrirAppExterna(intent: Intent, mensajeErrorId: Int) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, mensajeErrorId, Toast.LENGTH_LONG).show()
        }
    }
}
