package com.example.miagenda.modelo

// Modelo de datos de un contacto.
// Si el id esta vacio, es un contacto nuevo que aun no se ha guardado.
data class Contacto(
    val id: String = "",
    val nombre: String,
    val telefono: String,
    val email: String? = null,        // opcional
    val categoria: String = "Otros",
    val favorito: Boolean = false,
    val notas: String? = null          // opcional
)
