package com.example.crisalida.ui.theme.screens

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.crisalida.data.CobrosRepositorio
import com.example.crisalida.data.CuentaCobrosResponse
import com.example.crisalida.data.EstadoCobros
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.SesionActual
import com.example.crisalida.data.cobrosNoDisponibles
import com.example.crisalida.data.esEnlaceDeStripe
import com.example.crisalida.data.estadoCobrosDe
import com.example.crisalida.data.mostrarTarjetaCobros
import com.example.crisalida.data.textoFilaCobros
import com.example.crisalida.data.textosCobros
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import kotlinx.coroutines.launch

/**
 * Tarjeta «Cobros» del Perfil de la vendedora (issue 13.5b).
 *
 * Muestra en qué va su verificación con Stripe (sin activar, en revisión, activos) y, si hace falta, un botón que abre
 * el registro de Stripe en el navegador. Al volver a la app (aunque sea con el botón de atrás) el estado se consulta otra vez.
 * No se ve para la compradora, en modo camuflaje, ni cuando los pagos están apagados en el servidor.
 * Cuando los cobros ya están activos tampoco se ve (15.1b): el estado queda en la fila «Cobros» de Configuración (FilaEstadoCobros).
 * Los datos de identidad nunca pasan por la app: los captura Stripe en su página.
 */
@Composable
fun TarjetaCobros(modifier: Modifier = Modifier) {
    if (SesionActual.esCompradora || SesionActual.esCamuflaje) return

    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var intento by remember { mutableIntStateOf(0) }
    val resultado by produceState<ResultadoApi<CuentaCobrosResponse>?>(null, intento) {
        value = null
        value = CobrosRepositorio.miEstado()
    }
    var ocupado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var esperandoRegreso by remember { mutableStateOf(false) }   // true desde que se abre Stripe hasta que se vuelve a la app

    // Al volver del navegador se consulta de nuevo: así el estado se actualiza sin tener que salir del Perfil
    val dueno = contexto.comoLifecycleOwner()
    DisposableEffect(dueno) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME && esperandoRegreso) {
                esperandoRegreso = false
                intento++
            }
        }
        dueno?.lifecycle?.addObserver(observador)
        onDispose { dueno?.lifecycle?.removeObserver(observador) }
    }

    when (val r = resultado) {
        null -> return                                              // cargando: no se muestra nada todavía
        is ResultadoApi.Error -> {
            if (cobrosNoDisponibles(r.codigoHttp)) return           // pagos apagados o sesión sin permiso: la tarjeta no existe
            MarcoCobros(modifier) {
                MensajeError("No pudimos ver el estado de tus cobros. ${r.mensaje}", onReintentar = { intento++ })
            }
            return
        }
        is ResultadoApi.Exito -> Unit
    }
    val cuenta = (resultado as ResultadoApi.Exito).datos
    val estado = estadoCobrosDe(cuenta.estado, cuenta.puedeRecibirDinero)
    val textos = textosCobros(estado, cuenta.tieneCuenta)

    // Con los cobros activos la tarjeta desaparece del Perfil (15.1b). El aviso de abajo sigue disponible.
    if (mostrarTarjetaCobros(estado)) MarcoCobros(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Cobros", fontFamily = OutfitFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                color = Paleta.titulo, modifier = Modifier.semantics { heading() }
            )
            EtiquetaEstado(estado, textos.etiqueta)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            textos.detalle, fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (textos.boton != null) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    scope.launch {
                        ocupado = true
                        when (val r = CobrosRepositorio.pedirEnlace()) {
                            is ResultadoApi.Exito -> {
                                val enlace = r.datos.enlace
                                when {
                                    enlace == null -> { intento++; mensaje = "Tus cobros ya están activos." }
                                    !esEnlaceDeStripe(enlace) -> mensaje = "No pudimos abrir el registro de Stripe. Inténtalo de nuevo más tarde."
                                    abrirEnNavegador(contexto, enlace) -> esperandoRegreso = true
                                    else -> mensaje = "No encontramos un navegador para abrir el registro de Stripe."
                                }
                            }
                            is ResultadoApi.Error -> mensaje =
                                if (cobrosNoDisponibles(r.codigoHttp)) "Los cobros no están disponibles por ahora. Inténtalo más tarde." else r.mensaje
                        }
                        ocupado = false
                    }
                },
                enabled = !ocupado,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Paleta.tituloFijo)
            ) {
                if (ocupado) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Paleta.blanco, strokeWidth = 2.dp)
                else Text(textos.boton, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.blanco)
            }
        }
        if (estado == EstadoCobros.EN_REVISION) {
            TextButton(onClick = { intento++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Actualizar estado", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, color = Paleta.titulo)
            }
        }
    }

    mensaje?.let { texto ->
        AlertDialog(
            onDismissRequest = { mensaje = null },
            text = { Text(texto, fontFamily = JakartaSansFont, color = Paleta.textoGris, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { mensaje = null }) { Text("Entendido", fontWeight = FontWeight.Bold, color = Paleta.titulo) } },
            containerColor = Paleta.superficie
        )
    }
}

/**
 * Fila «Cobros» de Configuración (issue 15.1b): el estado de los cobros de la vendedora, siempre visible aunque
 * la tarjeta del Perfil ya no se muestre. Solo informa: activarlos o continuar el registro se hace desde el Perfil.
 * No se ve para la compradora, en modo camuflaje ni con los pagos apagados en el servidor.
 */
@Composable
fun FilaEstadoCobros(modifier: Modifier = Modifier) {
    if (SesionActual.esCompradora || SesionActual.esCamuflaje) return

    var intento by remember { mutableIntStateOf(0) }
    val resultado by produceState<ResultadoApi<CuentaCobrosResponse>?>(null, intento) {
        value = null
        value = CobrosRepositorio.miEstado()
    }
    when (val r = resultado) {
        null -> return
        is ResultadoApi.Error -> {
            if (cobrosNoDisponibles(r.codigoHttp)) return
            Column(modifier.fillMaxWidth()) {
                Text("Cobros", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.titulo)
                MensajeError("No pudimos ver el estado de tus cobros. ${r.mensaje}", onReintentar = { intento++ })
            }
            return
        }
        is ResultadoApi.Exito -> Unit
    }
    val cuenta = (resultado as ResultadoApi.Exito).datos
    val estado = estadoCobrosDe(cuenta.estado, cuenta.puedeRecibirDinero)
    val textos = textosCobros(estado, cuenta.tieneCuenta)

    // Un solo bloque para TalkBack: «Cobros, Activos. Tu cuenta está verificada…»
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cobros", fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.titulo)
            EtiquetaEstado(estado, textos.etiqueta)
        }
        Spacer(Modifier.height(4.dp))
        Text(textoFilaCobros(estado), fontFamily = JakartaSansFont, fontSize = 14.sp, lineHeight = 19.sp, color = Paleta.textoGris)
    }
}

@Composable
private fun MarcoCobros(modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Paleta.superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = contenido)
    }
    Spacer(Modifier.height(16.dp))
}

// El estado va SIEMPRE con texto (no solo con color), para que se entienda con TalkBack y sin distinguir colores
@Composable
private fun EtiquetaEstado(estado: EstadoCobros, texto: String) {
    val (fondo, letra) = when (estado) {
        EstadoCobros.ACTIVOS -> Paleta.verdeSuaveFondo to Paleta.verdeSuaveTexto
        EstadoCobros.EN_REVISION -> Paleta.amarilloFondo to Paleta.amarilloTexto
        EstadoCobros.SIN_ACTIVAR -> Paleta.fondoItem to Paleta.textoAyuda
    }
    Text(
        texto, fontFamily = JakartaSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = letra,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// Abre la dirección en el navegador del teléfono. false si no hay ninguno que la pueda abrir.
private fun abrirEnNavegador(contexto: Context, enlace: String): Boolean = try {
    contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: Exception) {
    false
}

// La actividad es la que avisa cuándo la app vuelve a primer plano; el contexto de Compose puede venir envuelto
private fun Context.comoLifecycleOwner(): LifecycleOwner? {
    var actual: Context? = this
    while (actual is ContextWrapper) {
        if (actual is LifecycleOwner) return actual
        actual = actual.baseContext
    }
    return null
}