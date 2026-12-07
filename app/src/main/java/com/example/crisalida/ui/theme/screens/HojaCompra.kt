package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.crisalida.data.CONSULTAS_DE_CONFIRMACION
import com.example.crisalida.data.ComprasRepositorio
import com.example.crisalida.data.CompraResponse
import com.example.crisalida.data.ConfigPagosResponse
import com.example.crisalida.data.DesgloseResponse
import com.example.crisalida.data.ESPERA_ENTRE_CONSULTAS_MS
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.ResultadoPedido
import com.example.crisalida.data.claveParaReintentar
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.interpretarPedido
import com.example.crisalida.data.nuevaClaveDeCompra
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.textoPorcentaje
import com.example.crisalida.ui.theme.*
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ================================================================
 * Hoja de compra (issue 13.7b): precio, comisión y total SIEMPRE a la vista, y la hoja de pago de Stripe (tarjeta y Google Pay).
 * - La app solo usa la clave publicable. Los datos de tarjeta los captura Stripe; esta pantalla nunca los ve.
 * - El éxito se muestra cuando el SERVIDOR confirma el pago (por el webhook de Stripe), no cuando la hoja de pago se cierra.
 * - Si el pago falla o se cancela se explica y se puede reintentar; la clave de idempotencia evita cobrar dos veces.
 * ================================================================ */

private sealed interface PasoCompra {
    data object Preparando : PasoCompra                               // consultando el desglose y la configuración
    data class Resumen(val desglose: DesgloseResponse, val config: ConfigPagosResponse) : PasoCompra
    data object Creando : PasoCompra                                  // creando el pedido en el servidor
    data object EnHojaDePago : PasoCompra                             // Stripe tiene la pantalla
    data object Confirmando : PasoCompra                              // esperando que el servidor confirme
    data object Pagado : PasoCompra
    data class SinConfirmar(val aviso: String) : PasoCompra           // el servidor aún no confirma: no se dice «pagado»
    data class ConProblema(val titulo: String, val explicacion: String, val puedeReintentar: Boolean) : PasoCompra
}

@Composable
fun HojaCompra(
    publicacionId: String,
    titulo: String,
    onCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    var paso by remember { mutableStateOf<PasoCompra>(PasoCompra.Preparando) }
    // una clave por intento de compra: sobrevive a girar la pantalla; reintentar con la misma no cobra dos veces
    var clave by rememberSaveable { mutableStateOf(nuevaClaveDeCompra()) }
    var pedidoId by rememberSaveable { mutableStateOf<String?>(null) }
    var datosPago by remember { mutableStateOf<Pair<DesgloseResponse, ConfigPagosResponse>?>(null) }

    suspend fun preparar() {
        paso = PasoCompra.Preparando
        val config = ComprasRepositorio.config()
        if (config is ResultadoApi.Error) { paso = problemaDe(config, "No pudimos preparar el pago"); return }
        val desglose = ComprasRepositorio.desglose(publicacionId)
        if (desglose is ResultadoApi.Error) { paso = problemaDe(desglose, "No pudimos calcular el total"); return }
        val c = (config as ResultadoApi.Exito).datos
        val d = (desglose as ResultadoApi.Exito).datos
        datosPago = d to c
        paso = PasoCompra.Resumen(d, c)
    }

    // le pregunta al servidor (no a Stripe) si ya confirmó el pago
    suspend fun confirmarConElServidor(id: String) {
        paso = PasoCompra.Confirmando
        repeat(CONSULTAS_DE_CONFIRMACION) {
            val r = ComprasRepositorio.estado(id)
            if (r is ResultadoApi.Exito) {
                when (interpretarPedido(r.datos.estado, r.datos.pagado)) {
                    ResultadoPedido.PAGADO -> { paso = PasoCompra.Pagado; return }
                    ResultadoPedido.RECHAZADO -> {
                        clave = claveParaReintentar(clave, ResultadoPedido.RECHAZADO)
                        paso = PasoCompra.ConProblema(
                            "No se pudo completar el pago",
                            "Tu banco o la tarjeta no aprobaron el cobro. No se te cobró. Puedes intentar con otra tarjeta o con Google Pay.",
                            puedeReintentar = true
                        )
                        return
                    }
                    ResultadoPedido.CANCELADO -> {
                        clave = claveParaReintentar(clave, ResultadoPedido.CANCELADO)
                        paso = PasoCompra.ConProblema(
                            "La compra se canceló",
                            "No se te cobró. Si todavía quieres este artículo, puedes empezar de nuevo.",
                            puedeReintentar = true
                        )
                        return
                    }
                    ResultadoPedido.ESPERANDO -> Unit
                }
            }
            delay(ESPERA_ENTRE_CONSULTAS_MS)
        }
        paso = PasoCompra.SinConfirmar(
            "Todavía no recibimos la confirmación de tu pago. Si ya te llegó el cargo, no pagues otra vez: " +
                    "toca «Revisar de nuevo» en unos segundos."
        )
    }

    // qué pasó con la hoja de pago de Stripe. «Completed» NO significa pagado: solo avisa que hay que preguntarle al servidor
    val alTerminarHoja: (PaymentSheetResult) -> Unit = { resultado ->
        val id = pedidoId
        alcance.launch {
            when (resultado) {
                is PaymentSheetResult.Completed -> if (id != null) confirmarConElServidor(id)
                is PaymentSheetResult.Canceled -> {
                    // cerró la hoja sin pagar: el pedido sigue pendiente y reintentar usa la MISMA clave
                    paso = datosPago?.let { PasoCompra.Resumen(it.first, it.second) } ?: PasoCompra.Preparando
                    if (datosPago == null) preparar()
                }
                is PaymentSheetResult.Failed -> {
                    val estado = id?.let { ComprasRepositorio.estado(it) }
                    val interpretado = (estado as? ResultadoApi.Exito)?.let { interpretarPedido(it.datos.estado, it.datos.pagado) }
                    if (interpretado == ResultadoPedido.PAGADO) { paso = PasoCompra.Pagado; return@launch }
                    if (interpretado != null) clave = claveParaReintentar(clave, interpretado)
                    paso = PasoCompra.ConProblema(
                        "No se pudo completar el pago",
                        "El pago no pasó. No se te cobró. Revisa los datos de la tarjeta, prueba con otra o usa Google Pay.",
                        puedeReintentar = true
                    )
                }
            }
        }
    }
    val alTerminarActual by rememberUpdatedState(alTerminarHoja)
    val hoja = PaymentSheet.Builder { r -> alTerminarActual(r) }.build()

    LaunchedEffect(publicacionId) { if (datosPago == null) preparar() }

    fun pagar(config: ConfigPagosResponse) {
        alcance.launch {
            paso = PasoCompra.Creando
            when (val r = ComprasRepositorio.comprar(publicacionId, clave)) {
                is ResultadoApi.Error -> paso = problemaDe(r, "No pudimos iniciar el pago")
                is ResultadoApi.Exito -> {
                    val compra: CompraResponse = r.datos
                    pedidoId = compra.pedidoId
                    // SOLO la clave publicable: la secreta vive únicamente en el servidor
                    PaymentConfiguration.init(contexto.applicationContext, config.clavePublicable)
                    val ajustes = PaymentSheet.Configuration.Builder("Crisálida")
                        .googlePay(
                            PaymentSheet.GooglePayConfiguration(
                                environment = if (config.modo == "prueba") PaymentSheet.GooglePayConfiguration.Environment.Test
                                else PaymentSheet.GooglePayConfiguration.Environment.Production,
                                countryCode = "MX",
                                currencyCode = compra.moneda
                            )
                        )
                        .build()
                    paso = PasoCompra.EnHojaDePago
                    hoja.presentWithPaymentIntent(compra.clientSecret, ajustes)
                }
            }
        }
    }

    val ocupado = paso is PasoCompra.Preparando || paso is PasoCompra.Creando || paso is PasoCompra.Confirmando || paso is PasoCompra.EnHojaDePago

    AlertDialog(
        onDismissRequest = { if (!ocupado) onCerrar() },
        properties = DialogProperties(dismissOnBackPress = !ocupado, dismissOnClickOutside = false),
        containerColor = Paleta.superficie,
        title = {
            Text(
                when (paso) {
                    is PasoCompra.Pagado -> "¡Pago confirmado!"
                    is PasoCompra.ConProblema -> (paso as PasoCompra.ConProblema).titulo
                    is PasoCompra.SinConfirmar -> "Seguimos esperando"
                    else -> "Pagar"
                },
                fontFamily = OutfitFont, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {       // se desplaza con texto grande
                when (val p = paso) {
                    is PasoCompra.Preparando -> Cargando("Preparando tu pago…")
                    is PasoCompra.Creando -> Cargando("Creando tu pedido…")
                    is PasoCompra.EnHojaDePago -> Cargando("Esperando la hoja de pago…")
                    is PasoCompra.Confirmando -> Cargando("Confirmando tu pago con el servidor…")
                    is PasoCompra.Resumen -> {
                        Texto(titulo, negrita = true)
                        Spacer(Modifier.height(12.dp))
                        FilaDesglose("Precio", p.desglose.precioCentavos)
                        FilaDesglose("Comisión de Crisálida (${textoPorcentaje(p.desglose.comisionPorcentaje)})", p.desglose.comisionCentavos)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        FilaDesglose("Total", p.desglose.totalCentavos, destacada = true)
                        Spacer(Modifier.height(12.dp))
                        Texto("Puedes pagar con tarjeta o con Google Pay. Los datos de tu tarjeta los recibe Stripe; Crisálida nunca los ve.", chico = true)
                        if (p.config.modo == "prueba") {
                            Spacer(Modifier.height(8.dp))
                            Texto("Modo de prueba: no se hace ningún cobro real.", chico = true)
                        }
                    }
                    is PasoCompra.Pagado -> {
                        Texto(
                            "Tu pago se confirmó. El dinero queda en custodia hasta que recibas tu compra. " +
                                    "Verás el seguimiento en tus pedidos.",
                            vivo = true
                        )
                    }
                    is PasoCompra.SinConfirmar -> Texto(p.aviso, vivo = true)
                    is PasoCompra.ConProblema -> Texto(p.explicacion, vivo = true)
                }
            }
        },
        confirmButton = {
            when (val p = paso) {
                is PasoCompra.Resumen -> Boton("Pagar ${formatearPesos(p.desglose.totalCentavos)}", descripcion = "Pagar ${pesosParaVoz(p.desglose.totalCentavos)}") { pagar(p.config) }
                is PasoCompra.Pagado -> Boton("Listo") { onCerrar() }
                is PasoCompra.SinConfirmar -> Boton("Revisar de nuevo") { pedidoId?.let { id -> alcance.launch { confirmarConElServidor(id) } } }
                is PasoCompra.ConProblema -> if (p.puedeReintentar) Boton("Intentar de nuevo") {
                    val d = datosPago
                    if (d != null) { paso = PasoCompra.Resumen(d.first, d.second) } else alcance.launch { preparar() }
                } else Boton("Cerrar") { onCerrar() }
                else -> Unit
            }
        },
        dismissButton = {
            when (paso) {
                is PasoCompra.Resumen, is PasoCompra.ConProblema, is PasoCompra.SinConfirmar ->
                    TextButton(onClick = onCerrar, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cerrar", color = ColorTextoEnlace, fontFamily = JakartaSansFont)
                    }
                else -> Unit
            }
        }
    )
}

private fun problemaDe(e: ResultadoApi.Error, titulo: String): PasoCompra.ConProblema {
    val texto = when {
        e.sinRespuesta -> "No hay conexión con el servidor. Revisa tu internet e inténtalo otra vez. No se te cobró."
        e.codigoHttp == 503 -> "Los pagos no están disponibles por ahora. Inténtalo más tarde."
        else -> e.mensaje
    }
    return PasoCompra.ConProblema(titulo, texto, puedeReintentar = e.codigoHttp != 403 && e.codigoHttp != 404)
}

@Composable
private fun Cargando(texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite; contentDescription = texto }
    ) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(12.dp))
        Text(texto, fontFamily = JakartaSansFont)
    }
}

@Composable
private fun Texto(t: String, negrita: Boolean = false, chico: Boolean = false, vivo: Boolean = false) {
    Text(
        t,
        fontFamily = if (negrita) OutfitFont else JakartaSansFont,
        fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
        fontSize = if (chico) 13.sp else 15.sp,
        lineHeight = if (chico) 18.sp else 21.sp,
        color = if (chico) Paleta.textoGris else Paleta.textoPrincipal,
        modifier = if (vivo) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    )
}

/** Una fila «nombre … monto»; TalkBack la lee como una sola frase: «Total: 291 pesos con 60 centavos». */
@Composable
private fun FilaDesglose(nombre: String, centavos: Int, destacada: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$nombre: ${pesosParaVoz(centavos)}" },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre, fontFamily = JakartaSansFont, fontSize = if (destacada) 17.sp else 15.sp,
            fontWeight = if (destacada) FontWeight.Bold else FontWeight.Normal, color = Paleta.textoPrincipal,
            modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp))
        Text(formatearPesos(centavos), fontFamily = OutfitFont, fontSize = if (destacada) 17.sp else 15.sp,
            fontWeight = FontWeight.Bold, color = Paleta.textoPrincipal)
    }
}

@Composable
private fun Boton(texto: String, descripcion: String? = null, alTocar: () -> Unit) {
    Button(
        onClick = alTocar,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeBoton),
        modifier = Modifier.heightIn(min = 48.dp).then(
            if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier
        )
    ) {
        Text(texto, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.blancoSuave)
    }
}
