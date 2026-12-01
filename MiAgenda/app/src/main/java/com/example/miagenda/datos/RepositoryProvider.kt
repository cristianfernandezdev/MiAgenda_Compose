package com.example.miagenda.datos

import android.content.Context

// Singleton que proporciona la instancia del repositorio.
// Asi todas las Activities usan la misma instancia.
object RepositoryProvider {

    private var instancia: AgendaRepository? = null

    fun get(context: Context): AgendaRepository {
        // Si ya existe, la devolvemos
        val actual = instancia
        if (actual != null) {
            return actual
        }

        // Si no, creamos una nueva y la guardamos
        val nueva = ApiAgendaRepository(context.applicationContext)
        instancia = nueva
        return nueva
    }
}
