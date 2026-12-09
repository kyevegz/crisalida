package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.ProgresoRepositorio
import com.example.crisalida.data.textoFloresPorSubir
import com.example.crisalida.data.textoNivelEnLista
import com.example.crisalida.data.textoProximoNivel
import com.example.crisalida.data.textoRequisitoNivel
import com.example.crisalida.ui.theme.ColorTextoPrincipal
import com.example.crisalida.ui.theme.ConEscalaLimitada
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta

/**
 * «¿Cómo subo de nivel?» en su propia pantalla (issue 15.2b). Antes era una tarjeta grande en el Perfil.
 * Muestra el nivel actual y cuánto falta, qué actividades cuentan y los 10 niveles, todos a la vista (sin desplegables).
 * Es una pantalla de la vendedora y se protege como el Perfil (ver ReglaRecientes: «como_subo_de_nivel»).
 */
@Composable
fun ComoSuboDeNivelScreen(onNavigate: (String) -> Unit, onVolver: () -> Unit) {
    val progreso = rememberProgreso(conCopiaLocal = true)
    val nivelesCarga = rememberCarga { soloVendedora { ProgresoRepositorio.niveles() } }
    val reglasCarga = rememberCarga { soloVendedora { ProgresoRepositorio.reglas() } }
    val datos = (progreso.estado as? Carga.Lista)?.datos
    val niveles = (nivelesCarga.estado as? Carga.Lista)?.datos?.niveles
    val reglas = (reglasCarga.estado as? Carga.Lista)?.datos?.reglas ?: emptyMap()

    CrisalidaScaffold(currentTitle = "¿Cómo subo de nivel?", selectedTab = 5, onNavigate = onNavigate) { innerPadding ->   // sigue resaltando Perfil
        ContenidoCentrado(innerPadding) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BarraVolver("Volver al perfil", onVolver)
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ConEscalaLimitada(tope = 1.3f) {
                        Text(
                            "¿Cómo subo de nivel?", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 28.sp,
                            color = Paleta.titulo, modifier = Modifier.semantics { heading() }
                        )
                    }

                    // dónde va ahora
                    Tarjeta {
                        Text(
                            datos?.let { "Nivel ${it.nivel.nivel}: ${it.nivel.nombre}" } ?: "Cargando tu nivel…",
                            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Paleta.titulo
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Paleta.barraFondo)) {
                            Box(
                                Modifier.fillMaxWidth(((datos?.nivel?.porcentaje ?: 0) / 100f).coerceIn(0f, 1f))
                                    .fillMaxHeight().clip(CircleShape).background(Paleta.barraProgreso)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            datos?.nivel?.let { textoProximoNivel(it) } ?: "",
                            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris
                        )
                    }

                    // qué cuenta
                    Tarjeta {
                        Text(
                            "Lo que cuenta", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            color = Paleta.titulo, modifier = Modifier.semantics { heading() }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tu nivel sube con tus actividades completadas. Estas son las que cuentan:",
                            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "-  Cada venta completada (cuando la compradora confirma que recibió su pedido)",
                            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = ColorTextoPrincipal
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "-  Cada microrreto que el contratista valida como bien hecho",
                            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = ColorTextoPrincipal
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            textoFloresPorSubir(reglas["nivel"]),
                            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris
                        )
                    }

                    // los 10 niveles, siempre a la vista
                    Tarjeta {
                        Text(
                            "Los niveles", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            color = Paleta.titulo, modifier = Modifier.semantics { heading() }
                        )
                        Spacer(Modifier.height(6.dp))
                        when {
                            niveles != null -> niveles.forEach { n ->
                                val esActual = n.nivel == datos?.nivel?.nivel
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(6.dp))
                                        .background(if (esActual) Paleta.barraFondo else Color.Transparent)
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        textoNivelEnLista(n.nivel, n.nombre, esActual),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        fontFamily = JakartaSansFont, fontSize = 14.sp,
                                        fontWeight = if (esActual) FontWeight.Bold else FontWeight.Normal, color = ColorTextoPrincipal
                                    )
                                    Text(
                                        textoRequisitoNivel(n.actividadesRequeridas),
                                        fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoGris
                                    )
                                }
                            }
                            nivelesCarga.estado is Carga.Falla -> MensajeError(
                                "No pudimos ver los niveles. ${(nivelesCarga.estado as Carga.Falla).mensaje}",
                                onReintentar = nivelesCarga.recargar
                            )
                            else -> Text("Cargando…", fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoGris)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tarjeta(contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = contenido)
    }
}