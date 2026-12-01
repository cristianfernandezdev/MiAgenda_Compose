package com.example.miagenda

import com.example.miagenda.util.esTelefonoValido
import org.junit.Assert.*
import org.junit.Test

// Tests de validacion del telefono
class ValidacionesTest {

    @Test
    fun telefonoAceptaExactamenteNueveDigitos() {
        // Casos validos
        assertTrue(esTelefonoValido("612345678"))
        assertTrue(esTelefonoValido("000000000"))

        // Casos invalidos
        assertFalse(esTelefonoValido(""))           // vacio
        assertFalse(esTelefonoValido("12345678"))   // 8 digitos
        assertFalse(esTelefonoValido("1234567890")) // 10 digitos
        assertFalse(esTelefonoValido("612 34567"))  // con espacio
        assertFalse(esTelefonoValido("61234567a"))  // con letra
    }
}
