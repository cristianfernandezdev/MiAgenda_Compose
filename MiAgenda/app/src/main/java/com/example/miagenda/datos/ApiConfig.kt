package com.example.miagenda.datos

// Configuracion de conexion con la API REST (PHP + MariaDB).
// Cambiar BASE_URL si cambia la IP del PC o el puerto de Apache.
object ApiConfig {
    const val BASE_URL = "http://172.18.110.232:8080/miagenda-api/index.php"
    const val API_KEY = "miagenda-clase-local-2026"
    const val TIMEOUT_MS = 10000
}
