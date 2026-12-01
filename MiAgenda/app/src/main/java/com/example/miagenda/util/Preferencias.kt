package com.example.miagenda.util

import android.content.Context

// Guarda los ajustes del usuario con SharedPreferences.
// - orden: como se ordena la lista ("nombre" o "categoria")
// - confirmar: si se pide confirmacion antes de borrar desde la lista
class Preferencias(context: Context) {

    private val prefs = context.getSharedPreferences("miagenda", Context.MODE_PRIVATE)

    // Getter y setter para el orden
    var orden: String
        get() {
            val valor = prefs.getString("orden", "nombre")
            if (valor != null) {
                return valor
            }
            return "nombre"
        }
        set(value) {
            prefs.edit().putString("orden", value).apply()
        }

    // Getter y setter para confirmar borrado
    var confirmar: Boolean
        get() {
            return prefs.getBoolean("confirmar", true)
        }
        set(value) {
            prefs.edit().putBoolean("confirmar", value).apply()
        }
}
