package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
 * Perfil de la compradora, pestaña «Mis retos»: el reto que dejó a medias (issue 12.3).
 * Si no hay borrador, no se ve nada. «Continuar» abre el formulario directo en el paso donde se quedó.
 */
@Composable
fun TarjetaBorradorRetoPerfil(onContinuar: () -> Unit) {
    val contexto = LocalContext.current
    var borrador by remember { mutableStateOf<BorradorReto.Guardado?>(null) }
    var confirmarDescartar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { borrador = withContext(Dispatchers.IO) { BorradorReto.leer(contexto) } }

    val b = borrador ?: return
    val titulo = b.datos.titulo.trim().ifBlank { "Reto sin título" }
    val fecha = if (b.actualizadoEn > 0)
        SimpleDateFormat("d 'de' MMMM, h:mm a", Locale("es", "MX")).format(Date(b.actualizadoEn)) else null

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Tu reto a medias", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                color = Paleta.titulo, modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(titulo, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.textoCampo, maxLines = 2)
            Text(
                "Te quedaste en el paso ${b.paso} de $TOTAL_PASOS_RETO: ${nombreDelPasoReto(b.paso)}" +
                        (fecha?.let { ". Guardado el $it." } ?: "."),
                fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 19.sp, color = Paleta.textoGris
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { BorradorReto.continuarAlAbrir = true; onContinuar() },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeOscuro)
                ) { Text("Continuar", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.blanco) }
                TextButton(onClick = { confirmarDescartar = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Descartar", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.titulo)
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(12.dp))

    if (confirmarDescartar) {
        AlertDialog(
            onDismissRequest = { confirmarDescartar = false },
            title = { Text("¿Descartar este borrador?", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.titulo) },
            text = { Text("Se borrará lo que escribiste y no se puede recuperar.", fontFamily = JakartaSansFont, color = Paleta.textoGris) },
            confirmButton = {
                TextButton(onClick = {
                    BorradorReto.borrar(contexto); borrador = null; confirmarDescartar = false
                }) { Text("Descartar", fontWeight = FontWeight.Bold, color = Paleta.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarDescartar = false }) { Text("Mejor no", color = Paleta.titulo) } },
            containerColor = Paleta.superficie
        )
    }
}
