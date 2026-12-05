package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.BorradorReto
import com.example.crisalida.data.TOTAL_PASOS_RETO
import com.example.crisalida.data.nombreDelPasoReto
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Perfil de la compradora, pestaña «Mis borradores» (issue 12.3): el reto que dejó a medias.
 * Igual que «Mis borradores» de la vendedora: cifrado, solo en este teléfono, sin fotos.
 * «Abrir y editar» entra al formulario directo en el paso donde se quedó.
 */
@Composable
fun SeccionBorradoresReto(onPublicarReto: () -> Unit) {
    val contexto = LocalContext.current
    var leido by remember { mutableStateOf(false) }
    var borrador by remember { mutableStateOf<BorradorReto.Guardado?>(null) }
    var porEliminar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        borrador = withContext(Dispatchers.IO) { BorradorReto.leer(contexto) }
        leido = true
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = Paleta.titulo, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "Mis borradores", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 28.sp,
            color = Paleta.titulo, modifier = Modifier.semantics { heading() }
        )
    }
    Text(
        "Se guardan cifrados solo en este teléfono, sin fotos.",
        fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris
    )
    Spacer(modifier = Modifier.height(16.dp))

    val b = borrador
    when {
        !leido -> CircularProgressIndicator(color = Paleta.titulo)
        b == null -> Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = Paleta.titulo, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Aún no tienes borradores", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Paleta.titulo, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Cuando dejes un reto a medias y toques «Guardar borrador», lo encontrarás aquí para seguir cuando quieras.",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoGris, textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onPublicarReto,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
            ) { Text("Crear un reto", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.blanco) }
        }
        else -> {
            val titulo = b.datos.titulo.trim().ifBlank { "Reto sin título" }
            val recompensa = b.datos.recompensa.toDoubleOrNull()?.let { " · " + String.format(Locale.US, "\$%.2f MXN", it) } ?: ""
            val fecha = if (b.actualizadoEn > 0)
                SimpleDateFormat("d MMM yyyy, HH:mm", Locale("es", "MX")).format(Date(b.actualizadoEn)) else null
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Paleta.fondoBorrador),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(titulo, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Paleta.titulo, maxLines = 2)
                    Text("Reto$recompensa", fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris)
                    Text(
                        "Te quedaste en el paso ${b.paso} de $TOTAL_PASOS_RETO: ${nombreDelPasoReto(b.paso)}",
                        fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris
                    )
                    fecha?.let { Text("Guardado: $it", fontFamily = JakartaSansFont, fontSize = 12.sp, color = Paleta.textoGris) }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { BorradorReto.continuarAlAbrir = true; onPublicarReto() },
                            modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
                        ) { Text("Abrir y editar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Paleta.blanco) }
                        OutlinedButton(
                            onClick = { porEliminar = true },
                            modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(10.dp)
                        ) { Text("Eliminar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Paleta.titulo) }
                    }
                }
            }
        }
    }

    if (porEliminar) {
        AlertDialog(
            onDismissRequest = { porEliminar = false },
            title = { Text("¿Eliminar este borrador?", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.titulo) },
            text = { Text("Se borrará de este teléfono. No se puede deshacer.", fontFamily = JakartaSansFont, color = Paleta.textoGris) },
            confirmButton = {
                TextButton(onClick = {
                    BorradorReto.borrar(contexto); borrador = null; porEliminar = false
                }) { Text("Eliminar", fontWeight = FontWeight.Bold, color = Paleta.titulo) }
            },
            dismissButton = { TextButton(onClick = { porEliminar = false }) { Text("Cancelar", color = Paleta.titulo) } },
            containerColor = Paleta.superficie
        )
    }
}
