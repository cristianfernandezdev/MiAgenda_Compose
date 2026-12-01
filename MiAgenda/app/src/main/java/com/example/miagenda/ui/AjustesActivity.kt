package com.example.miagenda.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import androidx.appcompat.widget.SwitchCompat
import android.widget.CompoundButton
import com.example.miagenda.R
import com.example.miagenda.util.ActividadConLogs
import com.example.miagenda.util.Preferencias

// Pantalla de ajustes: orden por defecto y confirmacion de borrado.
// Guarda los valores en SharedPreferences.
class AjustesActivity : ActividadConLogs() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ajustes)
        aplicarMargenesSistema(findViewById(R.id.settings_root))

        val preferencias = Preferencias(this)

        // --- Spinner de orden ---
        val spinnerOrden = findViewById<Spinner>(R.id.order_spinner)

        val adaptadorOrden = ArrayAdapter.createFromResource(
            this, R.array.orders, android.R.layout.simple_spinner_item
        )
        adaptadorOrden.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerOrden.adapter = adaptadorOrden

        // Seleccionamos el valor actual
        if (preferencias.orden == "categoria") {
            spinnerOrden.setSelection(1)
        } else {
            spinnerOrden.setSelection(0)
        }

        // Cuando el usuario cambia la seleccion, guardamos
        spinnerOrden.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 1) {
                    preferencias.orden = "categoria"
                } else {
                    preferencias.orden = "nombre"
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // No hacemos nada
            }
        }

        // --- Switch de confirmacion de borrado ---
        val switchConfirmar = findViewById<SwitchCompat>(R.id.confirm_switch)
        switchConfirmar.isChecked = preferencias.confirmar

        switchConfirmar.setOnCheckedChangeListener(object : CompoundButton.OnCheckedChangeListener {
            override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
                preferencias.confirmar = isChecked
            }
        })

        // --- Boton volver ---
        findViewById<Button>(R.id.settings_back).setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View) {
                finish()
            }
        })
    }
}
