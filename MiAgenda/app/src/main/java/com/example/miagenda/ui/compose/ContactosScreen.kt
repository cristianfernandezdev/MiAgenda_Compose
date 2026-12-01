package com.example.miagenda.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.ContactosUiState
import com.example.miagenda.ui.ContactosViewModel
import com.example.miagenda.ui.theme.MiAgendaTheme

@Composable
fun ContactosRoute(
    viewModel: ContactosViewModel,
    onContactoClick: (Contacto) -> Unit,
    onContactoLongClick: ((Contacto) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ContactosScreen(
        state = state,
        onContactoClick = onContactoClick,
        onReintentar = { viewModel.cargarContactos() },
        onContactoLongClick = onContactoLongClick
    )
}

@Composable
fun ContactosScreen(
    state: ContactosUiState,
    onContactoClick: (Contacto) -> Unit,
    modifier: Modifier = Modifier,
    onReintentar: (() -> Unit)? = null,
    onContactoLongClick: ((Contacto) -> Unit)? = null
) {
    when (state) {
        is ContactosUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is ContactosUiState.Error -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = state.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                if (onReintentar != null) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onReintentar) {
                        Text("Reintentar")
                    }
                }
            }
        }

        is ContactosUiState.Success -> {
            if (state.contactos.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aún no tienes contactos",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "cabecera") {
                        CabeceraAgenda(total = state.contactos.size)
                    }
                    items(state.contactos, key = { it.id }) { contacto ->
                        ContactoItem(
                            contacto = contacto,
                            onClick = onContactoClick,
                            onLongClick = onContactoLongClick
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContactosScreenPreview() {
    MiAgendaTheme {
        ContactosScreen(
            state = ContactosUiState.Success(
                listOf(
                    Contacto("1", "Ana Pérez", "600 111 222", "ana@mail.com", "Familia", true),
                    Contacto("2", "Luis Gómez", "600 333 444", null, "Amigos", false),
                    Contacto("3", "Marta Ruiz", "600 555 666", "marta@empresa.com", "Trabajo", false)
                )
            ),
            onContactoClick = {}
        )
    }
}
