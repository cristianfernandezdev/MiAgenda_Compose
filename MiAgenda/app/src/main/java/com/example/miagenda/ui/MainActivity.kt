package com.example.miagenda.ui

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SwitchCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.miagenda.R
import com.example.miagenda.datos.AgendaRepository
import com.example.miagenda.datos.RepositoryProvider
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.util.ActividadConLogs
import com.example.miagenda.util.Preferencias
import java.text.Collator
import java.util.Locale

// Pantalla principal: muestra la lista de contactos con busqueda,
// filtro de favoritos, contador y menu de opciones.
class MainActivity : ActividadConLogs(), ContactoAdapter.OnContactoListener {

    private lateinit var repository: AgendaRepository
    private lateinit var preferencias: Preferencias

    // Vistas principales
    private lateinit var switchFavoritos: SwitchCompat
    private lateinit var campoBusqueda: EditText
    private lateinit var adapter: ContactoAdapter

    // Lista completa de contactos cargados
    private var contactos: List<Contacto> = emptyList()

    // Texto actual de busqueda
    private var textoBusqueda = ""

    // Numero de generacion para ignorar respuestas antiguas
    private var generacion = 0

    // Evita borrar dos veces a la vez
    private var estaBorrando = false

    // =========================================================================
    // onCreate: configuramos toda la interfaz
    // =========================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        aplicarMargenesSistema(findViewById(R.id.main_root))

        repository = RepositoryProvider.get(this)
        preferencias = Preferencias(this)

        switchFavoritos = findViewById(R.id.favorites_switch)
        campoBusqueda = findViewById(R.id.search_input)

        // Restauramos estado si se ha girado la pantalla
        if (savedInstanceState != null) {
            switchFavoritos.isChecked = savedInstanceState.getBoolean("favoritos", false)
            textoBusqueda = savedInstanceState.getString("consulta", "")
        }

        // Configuramos el RecyclerView con el adapter
        // "this" porque MainActivity implementa OnContactoListener
        adapter = ContactoAdapter(this)

        val recyclerView = findViewById<RecyclerView>(R.id.contact_list)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Cuando cambia el switch de favoritos, refrescamos la lista
        switchFavoritos.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
                mostrarContactos()
            }
        })

        // Boton de buscar
        findViewById<Button>(R.id.search_button).setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                textoBusqueda = campoBusqueda.text.toString().trim()
                cargarContactos()
            }
        })

        // Boton de reintentar
        findViewById<Button>(R.id.retry_button).setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                cargarContactos()
            }
        })

        // Boton de anadir contacto
        findViewById<Button>(R.id.add_button).setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                abrirActividad(ContactoFormActivity::class.java, null)
            }
        })
    }

    // =========================================================================
    // Callbacks del adapter (OnContactoListener)
    // =========================================================================

    // Click normal: abrir detalle del contacto
    override fun onContactoClick(contacto: Contacto) {
        abrirActividad(ContactoDetalleActivity::class.java, contacto.id)
    }

    // Click largo: mostrar menu popup
    override fun onContactoLongClick(contacto: Contacto, vista: View) {
        mostrarMenuPopup(contacto, vista)
    }

    // =========================================================================
    // onResume: recargamos la lista cada vez que volvemos a esta pantalla
    // =========================================================================
    override fun onResume() {
        super.onResume()
        cargarContactos()
    }

    // =========================================================================
    // Guardamos estado para rotacion
    // =========================================================================
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("favoritos", switchFavoritos.isChecked)
        outState.putString("consulta", textoBusqueda)
        super.onSaveInstanceState(outState)
    }

    // =========================================================================
    // Menu de opciones (3 puntos arriba a la derecha)
    // =========================================================================
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.order_name) {
            preferencias.orden = "nombre"
            mostrarContactos()
            return true
        }
        if (item.itemId == R.id.order_category) {
            preferencias.orden = "categoria"
            mostrarContactos()
            return true
        }
        if (item.itemId == R.id.settings) {
            abrirActividad(AjustesActivity::class.java, null)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // =========================================================================
    // Abre otra Activity, opcionalmente con un id de contacto
    // =========================================================================
    private fun abrirActividad(clase: Class<*>, contactoId: String?) {
        val intent = Intent(this, clase)
        if (contactoId != null) {
            intent.putExtra("contacto_id", contactoId)
        }
        startActivity(intent)
    }

    // =========================================================================
    // Carga los contactos desde el servidor
    // =========================================================================
    private fun cargarContactos() {
        generacion = generacion + 1
        val miGeneracion = generacion

        // Mostramos el loading y ocultamos error
        findViewById<View>(R.id.loading).visibility = View.VISIBLE
        findViewById<View>(R.id.error_panel).visibility = View.GONE
        findViewById<View>(R.id.empty_state).visibility = View.GONE

        // Callback que maneja la respuesta del servidor
        val callback = object : AgendaRepository.CallbackLista {
            override fun onExito(lista: List<Contacto>) {
                if (isDestroyed || isFinishing || miGeneracion != generacion) return

                contactos = lista
                findViewById<View>(R.id.loading).visibility = View.GONE
                mostrarContactos()
            }

            override fun onError(mensaje: String) {
                if (isDestroyed || isFinishing || miGeneracion != generacion) return

                findViewById<View>(R.id.loading).visibility = View.GONE
                findViewById<View>(R.id.error_panel).visibility = View.VISIBLE
                findViewById<TextView>(R.id.error_text).text = mensaje
                contactos = emptyList()
                mostrarContactos()
                findViewById<View>(R.id.empty_state).visibility = View.GONE
            }
        }

        // Elegimos si buscar o cargar todos
        if (textoBusqueda.isEmpty()) {
            repository.obtenerTodos(callback)
        } else {
            repository.buscar(textoBusqueda, callback)
        }
    }

    // =========================================================================
    // Filtra, ordena y muestra los contactos en el RecyclerView
    // =========================================================================
    private fun mostrarContactos() {
        val collator = Collator.getInstance(Locale.forLanguageTag("es"))

        // Filtramos favoritos si el switch esta activado
        val filtrados = mutableListOf<Contacto>()
        for (contacto in contactos) {
            if (switchFavoritos.isChecked && !contacto.favorito) {
                continue
            }
            filtrados.add(contacto)
        }

        // Ordenamos segun la preferencia
        if (preferencias.orden == "categoria") {
            filtrados.sortWith(object : Comparator<Contacto> {
                override fun compare(a: Contacto, b: Contacto): Int {
                    val porCategoria = collator.compare(a.categoria, b.categoria)
                    if (porCategoria != 0) {
                        return porCategoria
                    }
                    return collator.compare(a.nombre, b.nombre)
                }
            })
        } else {
            filtrados.sortWith(object : Comparator<Contacto> {
                override fun compare(a: Contacto, b: Contacto): Int {
                    return collator.compare(a.nombre, b.nombre)
                }
            })
        }

        // Actualizamos el adapter
        adapter.mostrar(filtrados)

        // Actualizamos el contador
        val contador = findViewById<TextView>(R.id.counter)
        contador.text = getString(R.string.counter, filtrados.size, contactos.size)

        // Mostramos u ocultamos el mensaje de "sin resultados"
        if (filtrados.isEmpty()) {
            findViewById<View>(R.id.empty_state).visibility = View.VISIBLE
        } else {
            findViewById<View>(R.id.empty_state).visibility = View.GONE
        }
    }

    // =========================================================================
    // Menu popup al mantener pulsado un contacto (Editar / Eliminar)
    // =========================================================================
    private fun mostrarMenuPopup(contacto: Contacto, anchor: View) {
        if (estaBorrando) return

        val popup = PopupMenu(this, anchor)
        menuInflater.inflate(R.menu.contact_menu, popup.menu)

        popup.setOnMenuItemClickListener(object : PopupMenu.OnMenuItemClickListener {
            override fun onMenuItemClick(menuItem: MenuItem): Boolean {
                if (menuItem.itemId == R.id.edit_contact) {
                    abrirActividad(ContactoFormActivity::class.java, contacto.id)
                }
                if (menuItem.itemId == R.id.delete_contact) {
                    confirmarEliminacion(contacto)
                }
                return true
            }
        })

        popup.show()
    }

    // =========================================================================
    // Confirmar y eliminar un contacto
    // =========================================================================
    private fun confirmarEliminacion(contacto: Contacto) {
        if (preferencias.confirmar) {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, contacto.nombre))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, object : DialogInterface.OnClickListener {
                    override fun onClick(dialog: DialogInterface, which: Int) {
                        eliminarContacto(contacto)
                    }
                })
                .show()
        } else {
            eliminarContacto(contacto)
        }
    }

    private fun eliminarContacto(contacto: Contacto) {
        if (estaBorrando) return

        estaBorrando = true
        findViewById<View>(R.id.loading).visibility = View.VISIBLE

        repository.eliminar(contacto.id, object : AgendaRepository.CallbackSimple {
            override fun onExito() {
                if (!isDestroyed && !isFinishing) {
                    estaBorrando = false
                    cargarContactos()
                }
            }

            override fun onError(mensaje: String) {
                if (!isDestroyed && !isFinishing) {
                    estaBorrando = false
                    findViewById<View>(R.id.loading).visibility = View.GONE
                    Toast.makeText(this@MainActivity, mensaje, Toast.LENGTH_LONG).show()
                }
            }
        })
    }
}
