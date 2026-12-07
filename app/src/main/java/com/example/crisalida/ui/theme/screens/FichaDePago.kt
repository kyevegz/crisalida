package com.example.crisalida.ui.theme.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crisalida.data.AVISO_SIN_REEMBOLSO
import com.example.crisalida.data.CONFIRMACION_SIN_REEMBOLSO
import com.example.crisalida.data.InstruccionesPago
import com.example.crisalida.data.MetodoPago
import com.example.crisalida.data.correoValidoParaOxxo
import com.example.crisalida.data.esEnlaceDeStripe
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.formatearReferencia
import com.example.crisalida.data.montoParaCopiar
import com.example.crisalida.data.nombreValidoParaOxxo
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.referenciaParaVoz
import com.example.crisalida.data.textoVencimiento
import com.example.crisalida.ui.theme.*
import kotlinx.coroutines.delay

/* ================================================================
 * Piezas de la pantalla de pago para OXXO y transferencia (issue 13.8b):
 * elegir el método, los datos que pide OXXO y la ficha con lo que hay que pagar.
 * Todo se puede leer con TalkBack y crece con el texto grande (la pantalla que las contiene se desplaza).
 * ================================================================ */

/** Los métodos que el servidor permite para este monto, como una sola lista de opciones (una sola se elige). */
@Composable
internal fun SelectorDeMetodo(metodos: List<MetodoPago>, elegido: MetodoPago, alElegir: (MetodoPago) -> Unit) {
    Column(Modifier.selectableGroup()) {
        Text(
            "¿Cómo quieres pagar?",
            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.textoPrincipal,
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() }
        )
        metodos.forEach { metodo ->
            val seleccionado = metodo == elegido
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .selectable(selected = seleccionado, onClick = { alElegir(metodo) }, role = Role.RadioButton)
                    .padding(vertical = 6.dp)
                    // TalkBack lee: «OXXO. Pagas en efectivo…, seleccionado, botón de opción»
                    .semantics { contentDescription = "${metodo.nombre}. ${metodo.descripcion}" }
            ) {
                RadioButton(selected = seleccionado, onClick = null)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(metodo.nombre, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.textoPrincipal)
                    Text(metodo.descripcion, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris)
                }
            }
        }
    }
}

/**
 * Lo que OXXO necesita antes de dar la ficha: nombre, correo y haber leído que ese pago no se reembolsa.
 * El aviso va ANTES de pagar y hay que aceptarlo para continuar.
 */
@Composable
internal fun FormularioOxxo(
    nombre: String, alCambiarNombre: (String) -> Unit,
    correo: String, alCambiarCorreo: (String) -> Unit,
    acepto: Boolean, alCambiarAcepto: (Boolean) -> Unit
) {
    Column {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Paleta.textoGris.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                contentDescription = "Aviso importante. $AVISO_SIN_REEMBOLSO"
            }
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Importante", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.textoPrincipal)
                Spacer(Modifier.height(2.dp))
                Text(AVISO_SIN_REEMBOLSO, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoPrincipal)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .toggleable(value = acepto, onValueChange = alCambiarAcepto, role = Role.Checkbox)
        ) {
            Checkbox(checked = acepto, onCheckedChange = null)
            Spacer(Modifier.width(10.dp))
            Text(CONFIRMACION_SIN_REEMBOLSO, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoPrincipal)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Stripe pide tu nombre y tu correo para emitir la ficha. No los guardamos y nadie más los ve.",
            fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = nombre,
            onValueChange = { alCambiarNombre(it.take(100)) },
            label = { Text("Nombre completo") },
            singleLine = true,
            isError = nombre.isNotEmpty() && !nombreValidoParaOxxo(nombre),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, keyboardType = KeyboardType.Text),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = correo,
            onValueChange = { alCambiarCorreo(it.take(254)) },
            label = { Text("Correo electrónico") },
            singleLine = true,
            isError = correo.isNotEmpty() && !correoValidoParaOxxo(correo),
            supportingText = {
                if (correo.isNotEmpty() && !correoValidoParaOxxo(correo)) Text("Escribe un correo como nombre@correo.com")
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * La ficha de OXXO o las instrucciones de transferencia, con la referencia (que se puede copiar), el monto y el estado del pedido.
 * `estadoTexto` es el estado que confirmó el SERVIDOR (por ejemplo «Pendiente de pago»).
 */
@Composable
internal fun FichaDePago(
    metodo: MetodoPago,
    totalCentavos: Int,
    instrucciones: InstruccionesPago?,
    venceEn: String?,
    estadoTexto: String,
    aviso: String?,
    revisando: Boolean
) {
    val contexto = LocalContext.current
    var copiado by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiado) { if (copiado != null) { delay(3_000); copiado = null } }
    val alCopiar: (String, String) -> Unit = { etiqueta, texto ->
        copiado = if (copiarAlPortapapeles(contexto, etiqueta, texto)) "$etiqueta copiado" else "No se pudo copiar $etiqueta"
    }
    val vence = textoVencimiento(venceEn ?: instrucciones?.venceEn)
    val enlace = instrucciones?.url?.takeIf { esEnlaceDeStripe(it) }

    Column {
        // el estado se anuncia solo cuando cambia
        Text(
            if (revisando) "Estado: $estadoTexto. Revisando…" else "Estado: $estadoTexto",
            fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Paleta.textoPrincipal,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (aviso != null) {
            Spacer(Modifier.height(4.dp))
            Text(aviso, fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (metodo == MetodoPago.OXXO)
                "Paga en cualquier tienda OXXO: muestra la ficha con su código de barras o dicta la referencia al cajero. " +
                        "Se confirma al siguiente día hábil de que pagues."
            else
                "Haz una transferencia (SPEI) desde la app o la banca en línea de tu banco, por el monto exacto y con la referencia en el concepto. " +
                        "Se confirma en hasta 1 día hábil.",
            fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoPrincipal
        )
        Spacer(Modifier.height(10.dp))

        if (instrucciones == null || (instrucciones.referencia.isNullOrBlank() && instrucciones.clabe.isNullOrBlank())) {
            Text(
                "No pudimos cargar tu ficha en este momento. Toca «Ver si ya se confirmó» para intentarlo otra vez; tu pedido sigue vigente.",
                fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 20.sp, color = Paleta.textoPrincipal,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        } else if (metodo == MetodoPago.OXXO) {
            instrucciones.referencia?.let { DatoCopiable("Referencia", formatearReferencia(it), it.filter { c -> !c.isWhitespace() }, referenciaParaVoz(it), alCopiar) }
            Dato("Total a pagar", formatearPesos(totalCentavos), pesosParaVoz(totalCentavos))
        } else {
            instrucciones.banco?.let { Dato("Banco", it, it) }
            instrucciones.clabe?.let { DatoCopiable("CLABE", formatearReferencia(it), it.filter { c -> !c.isWhitespace() }, referenciaParaVoz(it), alCopiar) }
            instrucciones.referencia?.let { ref ->
                val soloDigitos = ref.all { it.isDigit() || it.isWhitespace() }
                DatoCopiable("Referencia", if (soloDigitos) formatearReferencia(ref) else ref, ref.filter { c -> !c.isWhitespace() },
                    if (soloDigitos) referenciaParaVoz(ref) else ref.toList().joinToString(" "), alCopiar)
            }
            DatoCopiable("Monto exacto", formatearPesos(totalCentavos), montoParaCopiar(totalCentavos), pesosParaVoz(totalCentavos), alCopiar)
        }
        if (vence != null) Dato("Vence", vence, "Vence el $vence")

        if (copiado != null) {
            Spacer(Modifier.height(4.dp))
            Text(copiado!!, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Paleta.textoPrincipal,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (enlace != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { abrirEnNavegador(contexto, enlace) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    if (metodo == MetodoPago.OXXO) "Ver la ficha con código de barras" else "Ver estas instrucciones en la página de Stripe",
                    fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = ColorTextoEnlace
                )
            }
        }
        if (metodo == MetodoPago.OXXO) {
            Spacer(Modifier.height(10.dp))
            Text("Recuerda: los pagos en OXXO no se reembolsan.", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                lineHeight = 18.sp, color = Paleta.textoPrincipal)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Puedes cerrar esta pantalla: tu pedido sigue vigente y esta información volverá a salir cuando toques «Comprar» en este artículo. " +
                    "El estado cambia a «Pagado» solo cuando el servidor confirma tu pago.",
            fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris
        )
    }
}

/** Una línea «nombre: valor» que TalkBack lee completa y con la voz que se le indique. */
@Composable
private fun Dato(nombre: String, valor: String, voz: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) { contentDescription = "$nombre: $voz" }
    ) {
        Text(nombre, fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris)
        Text(valor, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp, color = Paleta.textoPrincipal)
    }
}

/** Un dato con su botón «Copiar». `paraCopiar` va sin espacios; `voz` es lo que lee TalkBack (dígito por dígito). */
@Composable
private fun DatoCopiable(nombre: String, valor: String, paraCopiar: String, voz: String, alCopiar: (String, String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "$nombre: $voz" }
        ) {
            Text(nombre, fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris)
            Text(valor, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp, color = Paleta.textoPrincipal)
        }
        TextButton(
            onClick = { alCopiar(nombre, paraCopiar) },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Copiar $nombre" }
        ) {
            Text("Copiar", color = ColorTextoEnlace, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold)
        }
    }
}

private fun copiarAlPortapapeles(contexto: Context, etiqueta: String, texto: String): Boolean = try {
    val portapapeles = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    portapapeles.setPrimaryClip(ClipData.newPlainText(etiqueta, texto))
    true
} catch (e: Exception) {
    false
}

// Abre la dirección en el navegador del teléfono. false si no hay ninguno que la pueda abrir.
private fun abrirEnNavegador(contexto: Context, enlace: String): Boolean = try {
    contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: Exception) {
    false
}
