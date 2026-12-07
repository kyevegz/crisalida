package com.example.crisalida.ui.theme.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.crisalida.data.ArchivoElegido
import com.example.crisalida.data.ArchivoVistoDto
import com.example.crisalida.data.ColaEnvios
import com.example.crisalida.data.EntregasArchivos
import com.example.crisalida.data.EntregasRetoRepositorio
import com.example.crisalida.data.MAX_ARCHIVO_ENTREGA_BYTES
import com.example.crisalida.data.MAX_TEXTO_ENTREGA
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.TIPOS_ENTREGA_TEXTO
import com.example.crisalida.data.limpiarMensajeEntrega
import com.example.crisalida.data.mensajeDeErrorEntrega
import com.example.crisalida.data.problemaConArchivo
import com.example.crisalida.data.puedeEntregar
import com.example.crisalida.data.textoPeso
import com.example.crisalida.ui.theme.ColorTextoEnlace
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ================================================================
 * Entrega del trabajo en un reto (issue 13.11b).
 *  - DialogoEntregarReto: la vendedora escribe un mensaje y/o adjunta un archivo. Avisa al momento si el tipo o el peso no se
 *    permite. Sin conexión, la entrega queda en la cola de envíos (cifrada) y sale sola cuando vuelve el internet.
 *  - AvisoCambiosPedidos: si le rechazaron la entrega, ve el motivo y puede volver a entregar.
 *  - DialogoVerEntrega: quien publicó el reto ve el mensaje y abre el archivo (se descarga con su sesión; no hay enlace público).
 * ================================================================ */

/** Lee el archivo que eligió. Devuelve el archivo o el motivo por el que no sirve. Se llama fuera del hilo principal. */
private fun leerArchivoElegido(contexto: android.content.Context, uri: Uri): Pair<ArchivoElegido?, String?> {
    val resolver = contexto.contentResolver
    var nombre = "archivo"
    var peso: Int? = null
    try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { nombre = it }
                if (!c.isNull(1)) peso = c.getLong(1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
        }
    } catch (e: Exception) { }
    problemaConArchivo(nombre, peso)?.let { return null to it }
    return try {
        // se lee un byte de más para notar un archivo que pesa más de lo permitido aunque el teléfono no dijera su peso
        val bytes = resolver.openInputStream(uri)?.use { it.readNBytesLimitado(MAX_ARCHIVO_ENTREGA_BYTES + 1) }
            ?: return null to "No pudimos abrir ese archivo."
        problemaConArchivo(nombre, bytes.size)?.let { null to it } ?: (ArchivoElegido(nombre, bytes) to null)
    } catch (e: Exception) {
        null to "No pudimos leer ese archivo. Elige otro."
    }
}

private fun java.io.InputStream.readNBytesLimitado(maximo: Int): ByteArray {
    val salida = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (salida.size() < maximo) {
        val n = read(buffer, 0, minOf(buffer.size, maximo - salida.size()))
        if (n < 0) break
        salida.write(buffer, 0, n)
    }
    return salida.toByteArray()
}

/** El motivo por el que le pidieron cambios, si se lo pidieron. No muestra nada si no hay o no se pudo consultar. */
@Composable
fun AvisoCambiosPedidos(aceptacionId: String, modifier: Modifier = Modifier) {
    if (aceptacionId.isBlank()) return
    val resultado by produceState<ResultadoApi<com.example.crisalida.data.VerEntregaResponse>?>(null, aceptacionId) {
        value = EntregasRetoRepositorio.ver(aceptacionId)
    }
    val d = (resultado as? ResultadoApi.Exito)?.datos ?: return
    val motivo = d.motivoRechazo?.trim().orEmpty()
    if (d.estado != "aceptado" || d.rechazos <= 0 || motivo.isEmpty()) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Paleta.amarilloFondo)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    ) {
        Text("Te pidieron cambios", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.amarilloTexto)
        Spacer(Modifier.height(2.dp))
        Text(motivo, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.amarilloTexto)
        Text("Corrige tu trabajo y vuelve a entregar.", fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.amarilloTexto)
    }
    Spacer(Modifier.height(10.dp))
}

/**
 * La vendedora entrega su trabajo. [onEntregada] recibe true si quedó guardada en el teléfono por falta de internet
 * (todavía no la tiene el servidor) y false si ya llegó.
 */
@Composable
fun DialogoEntregarReto(
    aceptacionId: String,
    tituloReto: String,
    onCerrar: () -> Unit,
    onEntregada: (enCola: Boolean) -> Unit
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var texto by rememberSaveable { mutableStateOf("") }
    var archivo by remember { mutableStateOf<ArchivoElegido?>(null) }     // los bytes no se guardan al girar la pantalla
    var problemaArchivo by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }

    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val (elegido, problema) = withContext(Dispatchers.IO) { leerArchivoElegido(contexto, uri) }
            problemaArchivo = problema
            if (elegido != null) archivo = elegido
        }
    }

    AlertDialog(
        onDismissRequest = { if (!enviando) onCerrar() },
        properties = DialogProperties(dismissOnBackPress = !enviando, dismissOnClickOutside = false),
        containerColor = Paleta.superficie,
        title = {
            Text("Entregar mi trabajo", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {          // se desplaza con texto grande
                Text(tituloReto, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Paleta.textoPrincipal)
                Spacer(Modifier.height(8.dp))
                AvisoCambiosPedidos(aceptacionId)
                Text(
                    "Escribe un mensaje, adjunta un archivo o las dos cosas. Solo lo verá quien publicó el reto.",
                    fontFamily = JakartaSansFont, fontSize = 13.sp, lineHeight = 18.sp, color = Paleta.textoGris
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it.take(MAX_TEXTO_ENTREGA) },
                    label = { Text("Mensaje (opcional si adjuntas un archivo)") },
                    supportingText = { Text("${texto.length}/$MAX_TEXTO_ENTREGA") },
                    minLines = 3,
                    enabled = !enviando,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                val adjunto = archivo
                if (adjunto == null) {
                    OutlinedButton(
                        onClick = { problemaArchivo = null; elegir.launch(arrayOf("*/*")) },
                        enabled = !enviando,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Adjuntar un archivo", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, color = ColorTextoEnlace) }
                    Text(
                        "Puede ser $TIPOS_ENTREGA_TEXTO. Máximo 2 MB.",
                        fontFamily = JakartaSansFont, fontSize = 12.sp, lineHeight = 17.sp, color = Paleta.textoGris,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Paleta.fondoItem)
                            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.weight(1f).semantics(mergeDescendants = true) {
                                contentDescription = "Archivo adjunto: ${adjunto.nombre}, ${textoPeso(adjunto.bytes.size)}"
                            }
                        ) {
                            Text(adjunto.nombre, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Paleta.textoPrincipal)
                            Text(textoPeso(adjunto.bytes.size), fontFamily = JakartaSansFont, fontSize = 12.sp, color = Paleta.textoGris)
                        }
                        TextButton(
                            onClick = { archivo = null; problemaArchivo = null },
                            enabled = !enviando,
                            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Quitar el archivo ${adjunto.nombre}" }
                        ) { Text("Quitar", fontFamily = JakartaSansFont, color = ColorTextoEnlace) }
                    }
                }
                problemaArchivo?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        it, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                    )
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                    )
                }
                if (enviando) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite; contentDescription = "Enviando tu entrega"
                        }
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Enviando tu entrega…", fontFamily = JakartaSansFont, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    error = null
                    scope.launch {
                        enviando = true
                        when (val r = EntregasRetoRepositorio.entregar(aceptacionId, limpiarMensajeEntrega(texto), archivo)) {
                            is ResultadoApi.Exito -> onEntregada(r.datos.estado == ColaEnvios.ESTADO_EN_COLA)
                            is ResultadoApi.Error -> error = mensajeDeErrorEntrega(r)
                        }
                        enviando = false
                    }
                },
                enabled = puedeEntregar(texto, archivo) && !enviando,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeOscuro)
            ) { Text("Entregar", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, color = Paleta.blanco) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar, enabled = !enviando, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar", color = ColorTextoEnlace, fontFamily = JakartaSansFont)
            }
        }
    )
}

/** Quien publicó el reto ve lo que le entregaron y puede abrir el archivo. Validar y rechazar siguen en la tarjeta del reto. */
@Composable
fun DialogoVerEntrega(aceptacionId: String, seudonimo: String, tituloReto: String, onCerrar: () -> Unit) {
    val carga = rememberCarga(aceptacionId) { EntregasRetoRepositorio.ver(aceptacionId) }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Paleta.superficie,
        title = {
            Text("Entrega de $seudonimo", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tituloReto, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Paleta.textoPrincipal)
                Spacer(Modifier.height(10.dp))
                carga.Mostrar { d ->
                    val e = d.entrega
                    if (e == null) {
                        Text("Todavía no hay nada que ver.", fontFamily = JakartaSansFont, fontSize = 14.sp, color = Paleta.textoGris)
                    } else {
                        if (e.numero > 1) {
                            Text(
                                "Es su entrega número ${e.numero}: antes le pediste cambios.",
                                fontFamily = JakartaSansFont, fontSize = 13.sp, color = Paleta.textoGris
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        if (!e.texto.isNullOrBlank()) {
                            Text("Mensaje", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Paleta.titulo,
                                modifier = Modifier.semantics { heading() })
                            Text(e.texto, fontFamily = JakartaSansFont, fontSize = 15.sp, lineHeight = 21.sp, color = Paleta.textoPrincipal)
                            Spacer(Modifier.height(10.dp))
                        }
                        e.archivo?.let { FilaArchivoEntrega(aceptacionId, it) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cerrar", color = ColorTextoEnlace, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun FilaArchivoEntrega(aceptacionId: String, archivo: ArchivoVistoDto) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var abriendo by remember { mutableStateOf(false) }
    var problema by remember { mutableStateOf<String?>(null) }

    Text("Archivo", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Paleta.titulo,
        modifier = Modifier.semantics { heading() })
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "Archivo: ${archivo.nombre}, ${textoPeso(archivo.bytes)}" }) {
        Text(archivo.nombre, fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Paleta.textoPrincipal)
        Text(textoPeso(archivo.bytes), fontFamily = JakartaSansFont, fontSize = 12.sp, color = Paleta.textoGris)
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = {
            problema = null
            scope.launch {
                abriendo = true
                when (val r = EntregasRetoRepositorio.bajarArchivo(aceptacionId)) {
                    is ResultadoApi.Error -> problema = r.mensaje
                    is ResultadoApi.Exito -> {
                        val uri = withContext(Dispatchers.IO) { EntregasArchivos.guardarParaAbrir(contexto, archivo.nombre, r.datos) }
                        if (uri == null) problema = "No pudimos preparar el archivo para abrirlo."
                        else {
                            val abrir = Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, archivo.tipo ?: "*/*")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { contexto.startActivity(abrir) }
                            catch (e: ActivityNotFoundException) {
                                problema = "Tu teléfono no tiene una app para abrir este archivo (${archivo.nombre}). Instala una o pide que lo manden en otro formato."
                            }
                        }
                    }
                }
                abriendo = false
            }
        },
        enabled = !abriendo,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        if (abriendo) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        else Text("Abrir archivo", fontFamily = JakartaSansFont, fontWeight = FontWeight.SemiBold, color = ColorTextoEnlace)
    }
    problema?.let {
        Spacer(Modifier.height(6.dp))
        Text(
            it, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
        )
    }
}
