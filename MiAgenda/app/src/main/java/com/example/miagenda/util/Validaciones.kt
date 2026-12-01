package com.example.miagenda.util

// Valida que el telefono tenga exactamente 9 digitos numericos (0-9).
fun esTelefonoValido(telefono: String): Boolean {
    // Debe tener exactamente 9 caracteres
    if (telefono.length != 9) {
        return false
    }

    // Cada caracter debe ser un digito del 0 al 9
    for (caracter in telefono) {
        if (caracter < '0' || caracter > '9') {
            return false
        }
    }

    return true
}
