package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.crisalida.data.CompraItem
import com.example.crisalida.data.DETALLE_MAXIMO
import com.example.crisalida.data.MisComprasResponse
import com.example.crisalida.data.MotivoReembolso
import com.example.crisalida.data.ReembolsosRepositorio
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.explicacionSolicitud
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.mensajeDeErrorReembolso
import com.example.crisalida.data.mostrarBotonReembolso
import com.example.crisalida.data.motivosDisponibles
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.razonSinReembolso
import com.example.crisalida.data.resumenCompraParaVoz
import com.example.crisalida.data.solicitudEnCurso
import com.example.crisalida.data.textoEstadoSolicitud
import com.example.crisalida.data.textoFechaCorta
import com.example.crisalida.data.textoPlazos
import com.example.crisalida.ui.theme.ColorTextoEnlace
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.launch

/**
 * «Mis compras» de la compradora (issue 13.10b): sus pedidos ya pagados y, en cada uno, el reembolso:
 *  - botón «Pedir reembolso» (con motivo) mientras se pueda;
 *  - si no se puede (fuera de plazo, pago en OXXO...), la razón en palabras;
 *  - si ya pidió uno, su estado con texto (en revisión, aprobada, rechazada) y, si se rechazó, el motivo.
 * Las reglas las decide el servidor; la app solo las muestra. Los pedidos sin pagar no aparecen.
 */
@Composable
fun SeccionMisCompras(modifier: Modifier = Modifier) {
    val carga = rememberCarga {
        // con los pagos apagados el servidor responde 503: se ve como «sin compras», no como un error
        when (val r = ReembolsosRepositorio.misCompras()) {
            is ResultadoApi.Error -> if (r.codigoHttp == 503) ResultadoApi.Exito(MisComprasResponse()) else r
            else -> r
        }
    }
    var paraReembolso by remember { mutableStateOf<CompraItem?>(null) }

    carga.Mostrar(modifier) { datos ->
        if (datos.compras.isEmpty()) {
            Text(
                "Aún no tienes compras. Cuando pagues un producto o servicio, aquí verás tu pedido y podrás pedir un reembolso si lo necesitas.",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                datos.compras.forEach { compra ->
                    TarjetaCompra(compra, alPedirReembolso = { paraReembolso = compra })
                }
            }
        }
    }

    paraReembolso?.let { compra ->
        HojaReembolso(
            compra = compra,
            alCerrar = { huboCambio ->
                paraReembolso = null
                if (huboCambio) carga.recargar()       // al pedirlo, la tarjeta pasa a «En revisión»
            }
        )
    }
}

@Composable
private fun TarjetaCompra(compra: CompraItem, alPedirReembolso: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Paleta.fondoItem)
            .padding(14.dp)
    ) {
        // una sola frase para TalkBack: producto, cuánto pagó, de quién y cómo va su reembolso
        Column(Modifier.semantics(mergeDescendants = true) { contentDescription = resumenCompraParaVoz(compra) }) {
            Text(
                compra.publicacion ?: "Compra", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                color = Paleta.titulo
            )
            compra.vendedora?.takeIf { it.isNotBlank() }?.let {
                Text("De $it", fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Pagaste ${formatearPesos(compra.totalCentavos)}" + (textoFechaCorta(compra.pagadoEn)?.let { " el $it" } ?: ""),
                fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoPrincipal
            )
        }

        compra.solicitud?.let { solicitud ->
            Spacer(Modifier.height(10.dp))
            EtiquetaSolicitud(textoEstadoSolicitud(solicitud.estado), solicitud.estado)
            Spacer(Modifier.height(4.dp))
            Text(
                explicacionSolicitud(solicitud, compra.metodo),
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        if (mostrarBotonReembolso(compra)) {
            textoPlazos(compra)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = alPedirReembolso,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "Pedir reembolso", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    color = ColorTextoEnlace,
                    modifier = Modifier.semantics { contentDescription = "Pedir reembolso de ${compra.publicacion ?: "esta compra"}" }
                )
            }
        } else {
            razonSinReembolso(compra)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris)
            }
        }
    }
}

/** Etiqueta con TEXTO (nunca solo color) para el estado de la solicitud. */
@Composable
private fun EtiquetaSolicitud(texto: String, estado: String?) {
    val (fondo, letra) = when (estado) {
        "reembolsado" -> Paleta.verdeSuaveFondo to Paleta.verdeSuaveTexto
        "rechazado" -> Paleta.fondoError to Paleta.error
        else -> Paleta.amarilloFondo to Paleta.amarilloTexto
    }
    Text(
        texto, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = letra,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * Hoja para pedir el reembolso: elige el motivo (solo los que siguen vigentes), puede contar más y ve qué se le devuelve.
 * [alCerrar] avisa si se envió una solicitud (para recargar la lista).
 */
@Composable
private fun HojaReembolso(compra: CompraItem, alCerrar: (huboCambio: Boolean) -> Unit) {
    val motivos = remember(compra) { motivosDisponibles(compra.motivosVigentes) }
    val scope = rememberCoroutineScope()
    var elegido by rememberSaveable { mutableStateOf<String?>(motivos.singleOrNull()?.clave) }
    var detalle by rememberSaveable { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var enviado by remember { mutableStateOf(false) }

    fun enviar() {
        val motivo = motivos.firstOrNull { it.clave == elegido } ?: return
        scope.launch {
            ocupado = true
            error = null
            when (val r = ReembolsosRepositorio.solicitar(compra.pedidoId, motivo, detalle)) {
                is ResultadoApi.Exito -> enviado = true
                is ResultadoApi.Error -> error = mensajeDeErrorReembolso(r)
            }
            ocupado = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!ocupado) alCerrar(enviado) },
        properties = DialogProperties(dismissOnBackPress = !ocupado, dismissOnClickOutside = false),
        containerColor = Paleta.superficie,
        title = {
            Text(
                if (enviado) "Solicitud enviada" else "Pedir reembolso",
                fontFamily = OutfitFont, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {       // se desplaza con texto grande
                if (enviado) {
                    Text(
                        "Estamos revisando tu solicitud. Verás aquí en «Mis compras» si se aprueba o se rechaza.",
                        fontFamily = JakartaSansFont, fontSize = 15.sp, lineHeight = 21.sp, color = Paleta.textoPrincipal,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                } else {
                    Text(
                        "${compra.publicacion ?: "Tu compra"} · ${formatearPesos(compra.totalCentavos)}",
                        fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Paleta.textoPrincipal,
                        modifier = Modifier.semantics { contentDescription = "${compra.publicacion ?: "Tu compra"}, ${pesosParaVoz(compra.totalCentavos)}" }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("¿Por qué lo pides?", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Paleta.textoPrincipal,
                        modifier = Modifier.semantics { heading() })
                    Column(Modifier.selectableGroup()) {
                        motivos.forEach { m ->
                            OpcionMotivo(m, seleccionado = elegido == m.clave, habilitado = !ocupado) { elegido = m.clave }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = detalle,
                        onValueChange = { detalle = it.take(DETALLE_MAXIMO) },
                        label = { Text("Cuéntanos más (opcional)") },
                        supportingText = { Text("${detalle.length}/$DETALLE_MAXIMO") },
                        minLines = 3,
                        enabled = !ocupado,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Una persona del equipo revisa cada solicitud. Mientras tanto, el pago no se le transfiere a la vendedora.",
                        fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris
                    )
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            it, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                        )
                    }
                    if (ocupado) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite; contentDescription = "Enviando tu solicitud" }
                        ) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Enviando tu solicitud…", fontFamily = JakartaSansFont, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (enviado) {
                Button(onClick = { alCerrar(true) }, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeOscuro)) {
                    Text("Listo", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, color = Paleta.blanco)
                }
            } else {
                Button(
                    onClick = { enviar() },
                    enabled = elegido != null && !ocupado,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeOscuro)
                ) {
                    Text("Enviar solicitud", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, color = Paleta.blanco)
                }
            }
        },
        dismissButton = {
            if (!enviado) {
                TextButton(onClick = { alCerrar(false) }, enabled = !ocupado, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancelar", color = ColorTextoEnlace, fontFamily = JakartaSansFont)
                }
            }
        }
    )
}

@Composable
private fun OpcionMotivo(motivo: MotivoReembolso, seleccionado: Boolean, habilitado: Boolean, alElegir: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = seleccionado, enabled = habilitado, onClick = alElegir, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = seleccionado, onClick = null, enabled = habilitado)   // el clic lo recibe toda la fila
        Spacer(Modifier.width(10.dp))
        Column {
            Text(motivo.titulo, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Paleta.textoPrincipal)
            Text(motivo.descripcion, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris)
        }
    }
}
