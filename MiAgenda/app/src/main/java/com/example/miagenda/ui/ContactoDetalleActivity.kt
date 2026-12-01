package com.example.miagenda.ui

import android.content.ActivityNotFoundException
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.miagenda.R
import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.datos.RepositoryProvider
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.util.ActividadConLogs

// Pantalla de detalle: muestra todos los datos de un contacto
// y las acciones: Llamar, Enviar correo, Editar, Eliminar.
class ContactoDetalleActivity : ActividadConLogs() {

    private lateinit var repository: AgendaRepository

    // El contacto que estamos viendo
    private var contacto: Contacto? = null

    // Evita borrar dos veces a la vez
    private var estaBorrando = false

    // Vistas
    private lateinit var textoNombre: TextView
    private lateinit var textoTelefono: TextView
    private lateinit var textoEmail: TextView
    private lateinit var textoCategoria: TextView
    private lateinit var textoFavorito: TextView
    private lateinit var textoNotas: TextView
    private lateinit var textoError: TextView
    private lateinit var barraLoading: View
    private lateinit var botonReintentar: Button
    private lateinit var botonLlamar: Button
    private lateinit var botonCorreo: Button
    private lateinit var botonEditar: Button
    private lateinit var botonEliminar: Button

    // =========================================================================
    // onCreate
    // =========================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contacto_detalle)
        aplicarMargenesSistema(findViewById(R.id.detail_root))

        repository = RepositoryProvider.get(this)

        // Buscamos todas las vistas
        textoNombre = findViewById(R.id.detail_name)
        textoTelefono = findViewById(R.id.detail_phone)
        textoEmail = findViewById(R.id.detail_email)
        textoCategoria = findViewById(R.id.detail_category)
        textoFavorito = findViewById(R.id.detail_favorite)
        textoNotas = findViewById(R.id.detail_notes)
        textoError = findViewById(R.id.detail_error)
        barraLoading = findViewById(R.id.detail_loading)
        botonReintentar = findViewById(R.id.detail_retry)
        botonLlamar = findViewById(R.id.call_button)
        botonCorreo = findViewById(R.id.email_button)
        botonEditar = findViewById(R.id.edit_button)
        botonEliminar = findViewById(R.id.delete_button)

        // Boton Reintentar
        botonReintentar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                cargarContacto()
            }
        })

        // Boton Llamar (ACTION_DIAL abre el marcador sin llamar)
        botonLlamar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                val actual = contacto
                if (actual != null) {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", actual.telefono, null))
                    abrirAppExterna(intent, R.string.no_dialer)
                }
            }
        })

        // Boton Enviar correo (ACTION_SENDTO)
        botonCorreo.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                val actual = contacto
                if (actual != null && actual.email != null) {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", actual.email, null))
                    abrirAppExterna(intent, R.string.no_email_app)
                }
            }
        })

        // Boton Editar
        botonEditar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                val actual = contacto
                if (actual != null) {
                    val intent = Intent(this@ContactoDetalleActivity, ContactoFormActivity::class.java)
                    intent.putExtra("contacto_id", actual.id)
                    startActivity(intent)
                }
            }
        })

        // Boton Eliminar: siempre pide confirmacion en el detalle (RC6)
        botonEliminar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                val actual = contacto
                if (actual != null) {
                    AlertDialog.Builder(this@ContactoDetalleActivity)
                        .setTitle(R.string.delete_title)
                        .setMessage(getString(R.string.delete_message, actual.nombre))
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.delete, object : DialogInterface.OnClickListener {
                            override fun onClick(dialog: DialogInterface, which: Int) {
                                eliminarContacto()
                            }
                        })
                        .show()
                }
            }
        })
    }

    // =========================================================================
    // onResume: recargamos el contacto cada vez que volvemos
    // =========================================================================
    override fun onResume() {
        super.onResume()
        if (!estaBorrando) {
            cargarContacto()
        }
    }

    // =========================================================================
    // Carga el contacto del servidor
    // =========================================================================
    private fun cargarContacto() {
        habilitarBotones(false)
        barraLoading.visibility = View.VISIBLE
        textoError.text = ""
        botonReintentar.visibility = View.GONE

        val idExtra = intent.getStringExtra("contacto_id")
        val id: String
        if (idExtra != null) {
            id = idExtra
        } else {
            id = ""
        }

        repository.obtenerPorId(id, object : AgendaRepository.CallbackContacto {
            override fun onExito(contacto: Contacto?) {
                if (isDestroyed || isFinishing) return

                barraLoading.visibility = View.GONE
                // Guardamos el contacto recibido en la variable de la clase
                this@ContactoDetalleActivity.contacto = contacto

                if (contacto == null) {
                    mostrarError(getString(R.string.missing_contact))
                } else {
                    // Mostramos todos los datos
                    textoNombre.text = contacto.nombre
                    textoTelefono.text = getString(R.string.detail_phone_text, contacto.telefono)

                    // Email: si no tiene, mostramos "Sin especificar"
                    var emailMostrar = getString(R.string.not_specified)
                    if (contacto.email != null) {
                        emailMostrar = contacto.email
                    }
                    textoEmail.text = getString(R.string.detail_email_text, emailMostrar)

                    textoCategoria.text = getString(R.string.detail_category_text, contacto.categoria)

                    if (contacto.favorito) {
                        textoFavorito.setText(R.string.is_favorite)
                    } else {
                        textoFavorito.setText(R.string.not_favorite)
                    }

                    // Notas
                    var notasMostrar = getString(R.string.not_specified)
                    if (contacto.notas != null) {
                        notasMostrar = contacto.notas
                    }
                    textoNotas.text = getString(R.string.detail_notes_text, notasMostrar)

                    habilitarBotones(true)
                }
            }

            override fun onError(mensaje: String) {
                if (!isDestroyed && !isFinishing) {
                    mostrarError(mensaje)
                }
            }
        })
    }

    // =========================================================================
    // Elimina el contacto
    // =========================================================================
    private fun eliminarContacto() {
        if (estaBorrando) return
        val actual = contacto
        if (actual == null) return

        estaBorrando = true
        habilitarBotones(false)
        barraLoading.visibility = View.VISIBLE

        repository.eliminar(actual.id, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                if (!isDestroyed) {
                    finish()
                }
            }

            override fun onError(mensaje: String) {
                if (!isDestroyed && !isFinishing) {
                    estaBorrando = false
                    mostrarError(mensaje)
                    habilitarBotones(true)
                }
            }
        })
    }

    // =========================================================================
    // Habilita o deshabilita los botones de accion
    // =========================================================================
    private fun habilitarBotones(activar: Boolean) {
        botonLlamar.isEnabled = activar
        botonEditar.isEnabled = activar
        botonEliminar.isEnabled = activar

        // El boton de correo solo se activa si hay email
        val actual = contacto
        var tieneEmail = false
        if (actual != null && actual.email != null) {
            if (actual.email.isNotBlank()) {
                tieneEmail = true
            }
        }
        botonCorreo.isEnabled = activar && tieneEmail
    }

    // =========================================================================
    // Muestra un error y el boton de reintentar
    // =========================================================================
    private fun mostrarError(mensaje: String) {
        barraLoading.visibility = View.GONE
        textoError.text = mensaje
        botonReintentar.visibility = View.VISIBLE
    }

    // =========================================================================
    // Abre una app externa (telefono, email) con control de errores
    // =========================================================================
    private fun abrirAppExterna(intent: Intent, mensajeErrorId: Int) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, mensajeErrorId, Toast.LENGTH_LONG).show()
        }
    }
}
