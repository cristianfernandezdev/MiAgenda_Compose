package com.example.miagenda.datos

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.miagenda.R
import com.example.miagenda.modelo.Contacto
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

// Implementacion del repositorio que conecta con la API REST.
// Todas las peticiones de red se hacen en un hilo secundario.
// Los callbacks se ejecutan en el hilo principal (UI).
class ApiAgendaRepository(private val context: Context) : AgendaRepository {

    // Executor para lanzar tareas en segundo plano
    private val executor = Executors.newSingleThreadExecutor()

    // Handler para volver al hilo de la interfaz
    private val handlerPrincipal = Handler(Looper.getMainLooper())

    // Excepcion personalizada para errores controlados
    private class ErrorApi(val mensaje: String) : IOException(mensaje)

    // =========================================================================
    // Obtener todos los contactos
    // =========================================================================
    override fun obtenerTodos(callback: AgendaRepository.CallbackLista) {
        executor.execute(object : Runnable {
            override fun run() {
                try {
                    val lista = obtenerLista("/contactos")
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onExito(lista)
                        }
                    })
                } catch (e: Exception) {
                    Log.e("ApiAgenda", "Error en obtenerTodos", e)
                    val mensaje = mensajeDeError(e)
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onError(mensaje)
                        }
                    })
                }
            }
        })
    }

    // =========================================================================
    // Buscar contactos por texto
    // =========================================================================
    override fun buscar(texto: String, callback: AgendaRepository.CallbackLista) {
        executor.execute(object : Runnable {
            override fun run() {
                try {
                    val textoEncoded = URLEncoder.encode(texto, "UTF-8")
                    val lista = obtenerLista("/contactos?q=$textoEncoded")
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onExito(lista)
                        }
                    })
                } catch (e: Exception) {
                    Log.e("ApiAgenda", "Error en buscar", e)
                    val mensaje = mensajeDeError(e)
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onError(mensaje)
                        }
                    })
                }
            }
        })
    }

    // =========================================================================
    // Obtener un contacto por su id
    // =========================================================================
    override fun obtenerPorId(id: String, callback: AgendaRepository.CallbackContacto) {
        executor.execute(object : Runnable {
            override fun run() {
                try {
                    val idEncoded = URLEncoder.encode(id, "UTF-8")
                    val resultado = peticion("GET", "/contactos/$idEncoded")
                    val codigo = resultado.first
                    val cuerpo = resultado.second

                    val contacto: Contacto?
                    if (codigo == 404) {
                        contacto = null
                    } else {
                        contacto = jsonAContacto(JSONObject(cuerpo))
                    }

                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onExito(contacto)
                        }
                    })
                } catch (e: Exception) {
                    Log.e("ApiAgenda", "Error en obtenerPorId", e)
                    val mensaje = mensajeDeError(e)
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onError(mensaje)
                        }
                    })
                }
            }
        })
    }

    // =========================================================================
    // Guardar un contacto (crear o actualizar)
    // =========================================================================
    override fun guardar(contacto: Contacto, callback: AgendaRepository.CallbackSimple) {
        executor.execute(object : Runnable {
            override fun run() {
                try {
                    // Montamos el JSON con los datos del contacto
                    val json = JSONObject()
                    json.put("nombre", contacto.nombre)
                    json.put("telefono", contacto.telefono)
                    json.put("categoria", contacto.categoria)
                    json.put("favorito", contacto.favorito)

                    if (contacto.email != null) {
                        json.put("email", contacto.email)
                    } else {
                        json.put("email", JSONObject.NULL)
                    }

                    if (contacto.notas != null) {
                        json.put("notas", contacto.notas)
                    } else {
                        json.put("notas", JSONObject.NULL)
                    }

                    // Si el id esta vacio es nuevo (POST), si no es edicion (PUT)
                    val esNuevo = contacto.id.isEmpty()
                    val metodo: String
                    val ruta: String

                    if (esNuevo) {
                        metodo = "POST"
                        ruta = "/contactos"
                    } else {
                        metodo = "PUT"
                        ruta = "/contactos/" + URLEncoder.encode(contacto.id, "UTF-8")
                    }

                    val resultado = peticion(metodo, ruta, json)

                    if (resultado.first == 404) {
                        throw ErrorApi(context.getString(R.string.missing_contact))
                    }

                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onExito()
                        }
                    })
                } catch (e: Exception) {
                    Log.e("ApiAgenda", "Error en guardar", e)
                    val mensaje = mensajeDeError(e)
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onError(mensaje)
                        }
                    })
                }
            }
        })
    }

    // =========================================================================
    // Eliminar un contacto por su id
    // =========================================================================
    override fun eliminar(id: String, callback: AgendaRepository.CallbackSimple) {
        executor.execute(object : Runnable {
            override fun run() {
                try {
                    val idEncoded = URLEncoder.encode(id, "UTF-8")
                    val resultado = peticion("DELETE", "/contactos/$idEncoded")

                    if (resultado.first == 404) {
                        throw ErrorApi(context.getString(R.string.missing_contact))
                    }

                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onExito()
                        }
                    })
                } catch (e: Exception) {
                    Log.e("ApiAgenda", "Error en eliminar", e)
                    val mensaje = mensajeDeError(e)
                    handlerPrincipal.post(object : Runnable {
                        override fun run() {
                            callback.onError(mensaje)
                        }
                    })
                }
            }
        })
    }

    // =========================================================================
    // Convierte una excepcion en un mensaje de error para el usuario
    // =========================================================================
    private fun mensajeDeError(e: Exception): String {
        if (e is ErrorApi) {
            return e.mensaje
        }
        if (e is SocketTimeoutException) {
            return context.getString(R.string.timeout_error)
        }
        if (e is IOException) {
            return context.getString(R.string.network_error)
        }
        return context.getString(R.string.response_error)
    }

    // =========================================================================
    // Hace una peticion HTTP a la API
    // =========================================================================
    private fun peticion(metodo: String, ruta: String, datos: JSONObject? = null): Pair<Int, String> {
        val urlCompleta = ApiConfig.BASE_URL + ruta
        Log.d("ApiAgenda", "Peticion: $metodo $urlCompleta")

        val conexion = URL(urlCompleta).openConnection() as HttpURLConnection

        try {
            // Configuramos la conexion
            conexion.requestMethod = metodo
            conexion.connectTimeout = ApiConfig.TIMEOUT_MS
            conexion.readTimeout = ApiConfig.TIMEOUT_MS
            conexion.setRequestProperty("x-api-key", ApiConfig.API_KEY)
            conexion.setRequestProperty("Accept", "application/json")

            // Si hay datos, los enviamos en el cuerpo
            if (datos != null) {
                conexion.doOutput = true
                conexion.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                val writer = conexion.outputStream.bufferedWriter(Charsets.UTF_8)
                writer.write(datos.toString())
                writer.close()
            }

            // Leemos la respuesta
            val codigo = conexion.responseCode

            val stream = if (codigo in 200..299) {
                conexion.inputStream
            } else {
                conexion.errorStream
            }

            var cuerpo = ""
            if (stream != null) {
                val reader = stream.bufferedReader(Charsets.UTF_8)
                cuerpo = reader.readText()
                reader.close()
            }

            // Si el codigo no es 2xx ni 404, lanzamos error
            if (codigo !in 200..299 && codigo != 404) {
                val mensajeError: String
                if (codigo == 400) {
                    mensajeError = context.getString(R.string.invalid_data)
                } else if (codigo == 401) {
                    mensajeError = context.getString(R.string.auth_error)
                } else {
                    mensajeError = context.getString(R.string.server_error)
                }
                throw ErrorApi(mensajeError)
            }

            return Pair(codigo, cuerpo)

        } finally {
            conexion.disconnect()
        }
    }

    // =========================================================================
    // Convierte un JSONObject en un objeto Contacto
    // =========================================================================
    private fun jsonAContacto(json: JSONObject): Contacto {
        var email: String? = null
        if (!json.isNull("email")) {
            email = json.getString("email")
        }

        var notas: String? = null
        if (!json.isNull("notas")) {
            notas = json.getString("notas")
        }

        return Contacto(
            id = json.getString("id"),
            nombre = json.getString("nombre"),
            telefono = json.getString("telefono"),
            email = email,
            categoria = json.getString("categoria"),
            favorito = json.getBoolean("favorito"),
            notas = notas
        )
    }

    // =========================================================================
    // Obtiene una lista de contactos de una ruta GET
    // =========================================================================
    private fun obtenerLista(ruta: String): List<Contacto> {
        val resultado = peticion("GET", ruta)
        val codigo = resultado.first
        val cuerpo = resultado.second

        if (codigo != 200) {
            throw ErrorApi(context.getString(R.string.endpoint_error))
        }

        val array = JSONArray(cuerpo)
        val lista = mutableListOf<Contacto>()

        for (i in 0 until array.length()) {
            val contacto = jsonAContacto(array.getJSONObject(i))
            lista.add(contacto)
        }

        return lista
    }
}
