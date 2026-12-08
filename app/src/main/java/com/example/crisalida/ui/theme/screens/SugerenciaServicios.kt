package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.PublicacionDto
import com.example.crisalida.data.descripcionDeSugerencia
import com.example.crisalida.data.etiquetaDeTipo
import com.example.crisalida.data.precioDeSugerencia
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta

/**
 * Issue 13.12: «¿Es lo que buscas?». Se muestra al revisar un reto cuando ya hay servicios o productos parecidos.
 * - Cada servicio es una fila de al menos 48 dp que TalkBack lee completa (qué es, de quién y cuánto cuesta).
 * - «Ignorar» la quita; publicar el reto no depende de esta tarjeta.
 * - Aparece cuando termina la búsqueda, así que se anuncia sola (región «polite»).
 * El texto crece con el tamaño de letra: no hay alturas fijas.
 */
@Composable
fun TarjetaServiciosParecidos(
    servicios: List<PublicacionDto>,
    onVer: (String) -> Unit,
    onIgnorar: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (servicios.isEmpty()) return
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Paleta.fondoIntro),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "¿Es lo que buscas?",
                fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Paleta.titulo,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Estas usuarias ya ofrecen algo parecido, como servicio o como producto. Míralo antes de publicar tu reto; " +
                        "si no es lo que necesitas, puedes ignorar esta sugerencia y publicarlo igual.",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoCampo
            )
            Spacer(modifier = Modifier.height(8.dp))
            servicios.forEach { s ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
                    border = BorderStroke(1.dp, Paleta.titulo.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Abrir el servicio", role = Role.Button) { onVer(s.id) }
                        .semantics(mergeDescendants = true) { contentDescription = descripcionDeSugerencia(s) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(etiquetaDeTipo(s), fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Paleta.textoGris)
                            Text(s.titulo, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.textoCampo)
                            s.vendedora?.takeIf { it.isNotBlank() }?.let {
                                Text("de $it", fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris)
                            }
                        }
                        Text(
                            precioDeSugerencia(s),
                            fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Paleta.titulo
                        )
                    }
                }
            }
            TextButton(onClick = onIgnorar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Ignorar sugerencia", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.titulo)
            }
        }
    }
}
