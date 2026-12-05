package com.example.crisalida.ui.theme.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.LINEAS_AYUDA
import com.example.crisalida.data.LineaAyuda
import com.example.crisalida.data.SesionActual
import com.example.crisalida.data.descripcionParaLeer
import com.example.crisalida.data.numeroParaMarcar
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta

private const val TEXTO_LINEAS_AYUDA =
    "Si necesitas ayuda, recuerda que Guanajuato cuenta con líneas de atención gratuitas, confidenciales y " +
        "especializadas que operan las 24 horas del día, además de los números nacionales de emergencia."

/**
 * Tarjeta con las líneas de ayuda (issue 12.1). Se usa en Inicio (compradora y vendedora) y en «Respirar con Lilu»,
 * así que los teléfonos y sus textos solo se corrigen en un lugar: data/LineasAyuda.kt.
 * Tocar un número abre el marcador con el número escrito; nunca llama sola. En camuflaje no se muestra.
 */
@Composable
fun TarjetaLineasAyuda(modifier: Modifier = Modifier, conTitulo: Boolean = true) {
    if (SesionActual.esCamuflaje) return
    val contexto = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Paleta.fondoAyuda),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.Start) {
            if (conTitulo) {
                Text(
                    text = "Líneas de ayuda",
                    fontFamily = OutfitFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Paleta.titulo,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = TEXTO_LINEAS_AYUDA,
                fontFamily = JakartaSansFont,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Paleta.textoAyuda
            )
            Spacer(modifier = Modifier.height(14.dp))
            LINEAS_AYUDA.forEachIndexed { i, linea ->
                if (i > 0) Spacer(modifier = Modifier.height(8.dp))
                BotonLineaAyuda(linea, contexto)
            }
        }
    }
}

@Composable
private fun BotonLineaAyuda(linea: LineaAyuda, contexto: Context) {
    Surface(
        onClick = { abrirMarcador(contexto, linea) },
        shape = RoundedCornerShape(10.dp),
        color = Paleta.superficie,   // blanco en claro y oscuro suave en oscuro, para que el texto siempre contraste
        border = BorderStroke(1.dp, Paleta.titulo.copy(alpha = 0.35f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = descripcionParaLeer(linea)
                role = Role.Button
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Phone,
                contentDescription = null,   // el botón completo ya lo describe
                tint = Paleta.titulo,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                modifier = Modifier.weight(1f),
                text = "${linea.numero} (${linea.descripcion})",
                fontFamily = JakartaSansFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = Paleta.titulo
            )
        }
    }
}

// abre el marcador con el número escrito; la persona decide si llama
private fun abrirMarcador(contexto: Context, linea: LineaAyuda) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${numeroParaMarcar(linea.numero)}"))
    try {
        contexto.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(contexto, "Este dispositivo no tiene una app para hacer llamadas.", Toast.LENGTH_LONG).show()
    }
}
