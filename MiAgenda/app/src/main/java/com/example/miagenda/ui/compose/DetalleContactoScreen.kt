package com.example.miagenda.ui.compose

import android.util.Patterns
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.theme.MiAgendaTheme
import com.example.miagenda.util.esTelefonoValido

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleContactoScreen(
    contacto: Contacto,
    onGuardar: (Contacto) -> Unit,
    onBorrar: (Contacto) -> Unit,
    modifier: Modifier = Modifier,
    onLlamar: ((String) -> Unit)? = null,
    onEnviarCorreo: ((String) -> Unit)? = null,
    categorias: List<String> = listOf("Otros", "Familia", "Amigos", "Trabajo"),
    operacionEnCurso: Boolean = false,
    errorMensaje: String? = null
) {
    var nombre by rememberSaveable(contacto.id) { mutableStateOf(contacto.nombre) }
    var telefono by rememberSaveable(contacto.id) { mutableStateOf(contacto.telefono) }
    var email by rememberSaveable(contacto.id) { mutableStateOf(contacto.email.orEmpty()) }
    var categoria by rememberSaveable(contacto.id) { mutableStateOf(contacto.categoria) }
    var favorito by rememberSaveable(contacto.id) { mutableStateOf(contacto.favorito) }
    var notas by rememberSaveable(contacto.id) { mutableStateOf(contacto.notas.orEmpty()) }

    var errorTelefono by rememberSaveable(contacto.id) { mutableStateOf<String?>(null) }
    var errorEmail by rememberSaveable(contacto.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = telefono,
            onValueChange = {
                telefono = it
                errorTelefono = null
            },
            label = { Text("Teléfono") },
            singleLine = true,
            isError = errorTelefono != null,
            supportingText = errorTelefono?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                errorEmail = null
            },
            label = { Text("Email") },
            singleLine = true,
            isError = errorEmail != null,
            supportingText = errorEmail?.let { msg -> { Text(msg) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Categoría",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            categorias.forEach { opcion ->
                FilterChip(
                    selected = categoria == opcion,
                    onClick = { categoria = opcion },
                    label = { Text(opcion) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { favorito = !favorito },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = favorito,
                onCheckedChange = { favorito = it }
            )
            Text(
                text = "Marcar como favorito",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        OutlinedTextField(
            value = notas,
            onValueChange = { notas = it },
            label = { Text("Notas") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMensaje.isNullOrBlank()) {
            Text(
                text = errorMensaje,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val nombreLimpio = nombre.trim()
                    val telefonoLimpio = telefono.trim()
                    val emailLimpio = email.trim()
                    val notasLimpias = notas.trim()

                    val telefonoValido = esTelefonoValido(telefonoLimpio)
                    val emailValido = emailLimpio.isEmpty() ||
                        (emailLimpio.length <= 254 && Patterns.EMAIL_ADDRESS.matcher(emailLimpio).matches())

                    errorTelefono = if (telefonoValido) null else "El teléfono debe contener exactamente 9 dígitos (0–9)."
                    errorEmail = if (emailValido) null else "Introduce una dirección de email válida."

                    if (nombreLimpio.isNotEmpty() && telefonoValido && emailValido) {
                        onGuardar(
                            contacto.copy(
                                nombre = nombreLimpio,
                                telefono = telefonoLimpio,
                                email = emailLimpio.ifEmpty { null },
                                categoria = categoria,
                                favorito = favorito,
                                notas = notasLimpias.ifEmpty { null }
                            )
                        )
                    }
                },
                enabled = nombre.isNotBlank() && !operacionEnCurso,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Guardar")
            }

            OutlinedButton(
                onClick = { onBorrar(contacto) },
                enabled = !operacionEnCurso,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Borrar")
            }
        }

        if (onLlamar != null || onEnviarCorreo != null) {
            Spacer(Modifier.heightIn(min = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onLlamar != null) {
                    OutlinedButton(
                        onClick = { onLlamar(telefono.trim()) },
                        enabled = telefono.isNotBlank() && !operacionEnCurso,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Llamar")
                    }
                }
                if (onEnviarCorreo != null) {
                    OutlinedButton(
                        onClick = { onEnviarCorreo(email.trim()) },
                        enabled = email.isNotBlank() && !operacionEnCurso,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Enviar correo")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DetalleContactoPreview() {
    MiAgendaTheme {
        DetalleContactoScreen(
            contacto = Contacto(
                id = "1",
                nombre = "Ana Pérez",
                telefono = "600111222",
                email = "ana@mail.com",
                categoria = "Familia",
                favorito = true,
                notas = "Llamar por la tarde"
            ),
            onGuardar = {},
            onBorrar = {},
            onLlamar = {},
            onEnviarCorreo = {}
        )
    }
}
