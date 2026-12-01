package com.example.miagenda.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miagenda.R
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.compose.DetalleContactoScreen
import com.example.miagenda.ui.theme.MiAgendaTheme
import com.example.miagenda.util.ActividadConLogs

// Pantalla de detalle en Compose: permite editar, guardar, borrar,
// llamar y enviar correo manteniendo la navegacion y ViewModel actuales.
class ContactoDetalleActivity : ActividadConLogs() {

    private val viewModel: DetalleContactoViewModel by viewModels {
        DetalleContactoViewModel.factory(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val contactoId = intent.getStringExtra("contacto_id") ?: ""
        if (savedInstanceState == null && viewModel.contacto.value == null) {
            viewModel.cargar(contactoId, getString(R.string.missing_contact))
        }

        val categorias = resources.getStringArray(R.array.categories).toList()

        val composeDetalle = ComposeView(this).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                MiAgendaTheme {
                    val contacto by viewModel.contacto.collectAsStateWithLifecycle()
                    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
                    val error by viewModel.error.collectAsStateWithLifecycle()
                    val operacionEnCurso by viewModel.operacionEnCurso.collectAsStateWithLifecycle()

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val actual = contacto
                        when {
                            actual == null && cargando -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            actual == null -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = error ?: getString(R.string.missing_contact),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            viewModel.cargar(
                                                contactoId,
                                                getString(R.string.missing_contact)
                                            )
                                        }
                                    ) {
                                        Text(getString(R.string.retry))
                                    }
                                }
                            }

                            else -> {
                                DetalleContactoScreen(
                                    contacto = actual,
                                    onGuardar = { editado ->
                                        viewModel.guardar(
                                            contactoEditado = editado,
                                            onGuardado = {
                                                Toast.makeText(
                                                    this@ContactoDetalleActivity,
                                                    R.string.saved,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                finish()
                                            }
                                        )
                                    },
                                    onBorrar = { confirmarBorrado(it) },
                                    onLlamar = { telefono ->
                                        val intentDial = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.fromParts("tel", telefono, null)
                                        )
                                        abrirAppExterna(intentDial, R.string.no_dialer)
                                    },
                                    onEnviarCorreo = { email ->
                                        val intentMail = Intent(
                                            Intent.ACTION_SENDTO,
                                            Uri.fromParts("mailto", email, null)
                                        )
                                        abrirAppExterna(intentMail, R.string.no_email_app)
                                    },
                                    categorias = categorias,
                                    operacionEnCurso = operacionEnCurso || cargando,
                                    errorMensaje = error
                                )
                            }
                        }
                    }
                }
            }
        }

        setContentView(composeDetalle)
        aplicarMargenesSistema(composeDetalle)
    }

    private fun confirmarBorrado(contacto: Contacto) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, contacto.nombre))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.borrar(
                    contactoABorrar = contacto,
                    onBorrado = { finish() }
                )
            }
            .show()
    }

    private fun abrirAppExterna(intent: Intent, mensajeErrorId: Int) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, mensajeErrorId, Toast.LENGTH_LONG).show()
        }
    }
}
