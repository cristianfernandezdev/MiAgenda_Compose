package com.example.miagenda.ui.compose

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.miagenda.modelo.Contacto
import com.example.miagenda.ui.theme.MiAgendaTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactoItem(
    contacto: Contacto,
    onClick: (Contacto) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((Contacto) -> Unit)? = null
) {
    val inicial = contacto.nombre.trim().take(1).uppercase().ifEmpty { "?" }
    val shape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape),
        color = MaterialTheme.colorScheme.surface,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .combinedClickable(
                    onClickLabel = "Abrir contacto",
                    onClick = { onClick(contacto) },
                    onLongClickLabel = if (onLongClick != null) "Opciones del contacto" else null,
                    onLongClick = onLongClick?.let { accion -> { accion(contacto) } }
                )
                .semantics(mergeDescendants = true) {}
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = inicial,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contacto.nombre,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${contacto.telefono} · ${contacto.categoria}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                val email = contacto.email
                if (!email.isNullOrBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (contacto.favorito) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "★",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.semantics {
                        contentDescription = "Contacto favorito"
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, fontScale = 2.0f)
@Composable
private fun ContactoItemPreview() {
    MiAgendaTheme {
        ContactoItem(
            contacto = Contacto(
                id = "1",
                nombre = "Ana Pérez",
                telefono = "600111222",
                email = "ana@mail.com",
                categoria = "Familia",
                favorito = true
            ),
            onClick = {},
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ContactoItemNombreLargoPreview() {
    MiAgendaTheme {
        ContactoItem(
            contacto = Contacto(
                id = "2",
                nombre = "Maria de los Angeles Fernandez de Cordoba y Alvarez de Toledo",
                telefono = "600333444",
                email = "maria.fernandez.cordoba.toledo@ejemplo-largo.com",
                categoria = "Trabajo",
                favorito = false
            ),
            onClick = {},
            modifier = Modifier.padding(8.dp)
        )
    }
}
