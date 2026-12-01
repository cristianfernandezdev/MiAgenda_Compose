package com.example.miagenda.ui

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.example.miagenda.R
import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.datos.RepositoryProvider
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.util.ActividadConLogs
import com.example.miagenda.util.esTelefonoValido

// Formulario para crear o editar un contacto.
// Si recibe un "contacto_id" por Intent, es edicion; si no, es creacion.
class ContactoFormActivity : ActividadConLogs() {

    private lateinit var repository: AgendaRepository

    // Vistas del formulario
    private lateinit var campoNombre: EditText
    private lateinit var campoTelefono: EditText
    private lateinit var campoEmail: EditText
    private lateinit var campoNotas: EditText
    private lateinit var spinnerCategoria: Spinner
    private lateinit var checkFavorito: CheckBox
    private lateinit var textoTitulo: TextView
    private lateinit var textoError: TextView
    private lateinit var barraLoading: View
    private lateinit var botonReintentar: Button
    private lateinit var botonGuardar: Button

    // El id del contacto (vacio si es nuevo)
    private var contactoId = ""

    // Indica si ya hemos rellenado el formulario con datos del servidor
    private var yaRellenado = false

    // Indica si estamos guardando o cargando
    private var estaOcupado = false

    // =========================================================================
    // onCreate
    // =========================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contacto_form)
        aplicarMargenesSistema(findViewById(R.id.form_root))

        repository = RepositoryProvider.get(this)
        val idExtra = intent.getStringExtra("contacto_id")
        if (idExtra != null) {
            contactoId = idExtra
        } else {
            contactoId = ""
        }

        // Buscamos todas las vistas
        campoNombre = findViewById(R.id.name_input)
        campoTelefono = findViewById(R.id.phone_input)
        campoEmail = findViewById(R.id.email_input)
        campoNotas = findViewById(R.id.notes_input)
        spinnerCategoria = findViewById(R.id.category_input)
        checkFavorito = findViewById(R.id.favorite_input)
        textoTitulo = findViewById(R.id.form_title)
        textoError = findViewById(R.id.form_error)
        barraLoading = findViewById(R.id.form_loading)
        botonReintentar = findViewById(R.id.form_retry)
        botonGuardar = findViewById(R.id.save_button)

        // Configuramos el Spinner de categorias
        val adaptadorCategorias = ArrayAdapter.createFromResource(
            this, R.array.categories, android.R.layout.simple_spinner_item
        )
        adaptadorCategorias.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategoria.adapter = adaptadorCategorias

        // Titulo
        if (contactoId.isEmpty()) {
            textoTitulo.setText(R.string.new_contact)
        } else {
            textoTitulo.setText(R.string.edit_contact)
        }

        // Restauramos estado tras rotacion
        if (savedInstanceState != null) {
            yaRellenado = savedInstanceState.getBoolean("rellenado", false)
        }

        // Si es edicion y no hemos rellenado aun, cargamos del servidor
        if (contactoId.isNotEmpty() && !yaRellenado) {
            cargarContacto()
        }

        // Boton reintentar
        botonReintentar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                textoError.text = ""
                botonReintentar.visibility = View.GONE
                cargarContacto()
            }
        })

        // Boton guardar
        botonGuardar.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                guardarContacto()
            }
        })

        // Boton cancelar
        findViewById<Button>(R.id.cancel_button).setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                finish()
            }
        })
    }

    // =========================================================================
    // Guardamos estado para rotacion
    // =========================================================================
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("rellenado", yaRellenado)
        super.onSaveInstanceState(outState)
    }

    // =========================================================================
    // Carga un contacto existente del servidor para editar
    // =========================================================================
    private fun cargarContacto() {
        estaOcupado = true
        barraLoading.visibility = View.VISIBLE
        botonGuardar.isEnabled = false

        repository.obtenerPorId(contactoId, object : AgendaRepository.CallbackContacto {
            override fun onExito(contacto: Contacto?) {
                estaOcupado = false
                barraLoading.visibility = View.GONE

                if (contacto == null) {
                    textoError.text = getString(R.string.missing_contact)
                    botonReintentar.visibility = View.VISIBLE
                } else {
                    rellenarFormulario(contacto)
                    yaRellenado = true
                    botonGuardar.isEnabled = true
                }
            }

            override fun onError(mensaje: String) {
                estaOcupado = false
                barraLoading.visibility = View.GONE
                textoError.text = mensaje
                botonReintentar.visibility = View.VISIBLE
            }
        })
    }

    // =========================================================================
    // Rellena el formulario con los datos de un contacto
    // =========================================================================
    private fun rellenarFormulario(contacto: Contacto) {
        campoNombre.setText(contacto.nombre)
        campoTelefono.setText(contacto.telefono)
        campoEmail.setText(contacto.email)
        campoNotas.setText(contacto.notas)
        checkFavorito.isChecked = contacto.favorito

        // Seleccionamos la categoria correcta en el Spinner
        val categorias = resources.getStringArray(R.array.categories)
        var posicion = 0
        for (i in categorias.indices) {
            if (categorias[i] == contacto.categoria) {
                posicion = i
                break
            }
        }
        spinnerCategoria.setSelection(posicion)
    }

    // =========================================================================
    // Valida y guarda el contacto
    // =========================================================================
    private fun guardarContacto() {
        if (estaOcupado) return

        // Leemos los campos
        val nombre = campoNombre.text.toString().trim()
        val telefono = campoTelefono.text.toString().trim()
        val emailTexto = campoEmail.text.toString().trim()
        val notasTexto = campoNotas.text.toString().trim()

        // Email y notas: si estan vacios, son null
        var email: String? = null
        if (emailTexto.isNotEmpty()) {
            email = emailTexto
        }

        var notas: String? = null
        if (notasTexto.isNotEmpty()) {
            notas = notasTexto
        }

        // --- Validacion ---
        var hayError = false

        // Nombre obligatorio (1-100 caracteres)
        if (nombre.isEmpty() || nombre.length > 100) {
            campoNombre.error = getString(R.string.name_error)
            hayError = true
        } else {
            campoNombre.error = null
        }

        // Telefono: exactamente 9 digitos
        if (!esTelefonoValido(telefono)) {
            campoTelefono.error = getString(R.string.phone_error)
            hayError = true
        } else {
            campoTelefono.error = null
        }

        // Email: si se ha puesto, debe ser valido
        if (email != null) {
            val emailValido = email.length <= 254 && Patterns.EMAIL_ADDRESS.matcher(email).matches()
            if (!emailValido) {
                campoEmail.error = getString(R.string.email_error)
                hayError = true
            } else {
                campoEmail.error = null
            }
        } else {
            campoEmail.error = null
        }

        // Si hay errores, ponemos el foco en el primero
        if (hayError) {
            if (campoNombre.error != null) {
                campoNombre.requestFocus()
            } else if (campoTelefono.error != null) {
                campoTelefono.requestFocus()
            } else if (campoEmail.error != null) {
                campoEmail.requestFocus()
            }
            return
        }

        // --- Todo correcto: guardamos ---
        textoError.text = ""
        estaOcupado = true
        barraLoading.visibility = View.VISIBLE
        botonGuardar.isEnabled = false

        val contacto = Contacto(
            id = contactoId,
            nombre = nombre,
            telefono = telefono,
            email = email,
            categoria = spinnerCategoria.selectedItem.toString(),
            favorito = checkFavorito.isChecked,
            notas = notas
        )

        repository.guardar(contacto, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                estaOcupado = false
                barraLoading.visibility = View.GONE
                Toast.makeText(this@ContactoFormActivity, R.string.saved, Toast.LENGTH_SHORT).show()
                finish()
            }

            override fun onError(mensaje: String) {
                estaOcupado = false
                barraLoading.visibility = View.GONE
                botonGuardar.isEnabled = true
                textoError.text = mensaje
            }
        })
    }
}
