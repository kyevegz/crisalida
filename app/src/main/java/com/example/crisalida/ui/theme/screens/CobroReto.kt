package com.example.crisalida.ui.theme.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.crisalida.data.AVISO_ACEPTAR_COBRA
import com.example.crisalida.data.AVISO_PAGO_EN_CURSO
import com.example.crisalida.data.AVISO_RECHAZAR_NO_COBRA
import com.example.crisalida.data.CONSULTAS_DE_CONFIRMACION
import com.example.crisalida.data.ComprasRepositorio
import com.example.crisalida.data.ConfigPagosResponse
import com.example.crisalida.data.DesgloseResponse
import com.example.crisalida.data.ESPERA_ENTRE_CONSULTAS_MS
import com.example.crisalida.data.Haptica
import com.example.crisalida.data.INTERVALO_REVISION_FICHA_MS
import com.example.crisalida.data.InstruccionesPago
import com.example.crisalida.data.MetodoPago
import com.example.crisalida.data.PasoDeCobro
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.ResultadoPedido
import com.example.crisalida.data.RetosPublicadosRepositorio
import com.example.crisalida.data.claveParaReintentar
import com.example.crisalida.data.fichaCompleta
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.interpretarPedido
import com.example.crisalida.data.metodoDe
import com.example.crisalida.data.metodosOfrecidos
import com.example.crisalida.data.nuevaClaveDeCompra
import com.example.crisalida.data.pasoDeCobro
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.puedePagar
import com.example.crisalida.data.textoEstadoPedido
import com.example.crisalida.data.textoPagoConfirmado
import com.example.crisalida.data.textoPorcentaje
import com.example.crisalida.ui.theme.JakartaSansFont
import com.example.crisalida.ui.theme.OutfitFont
import com.example.crisalida.ui.theme.Paleta
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ================================================================
 * Aceptar y pagar la entrega de un reto con recompensa (issue 13.13b). Usa el MISMO flujo de pago de 13.7b y 13.8b:
 *  - Primero el desglose: recompensa, comisión de Crisálida y total, y se avisa que aceptar la entrega COBRA.
 *  - Tarjeta o Google Pay: la hoja de pago de Stripe. OXXO o transferencia: la ficha, y el pago queda «pendiente».
 * - La app solo usa la clave publicable y nunca ve datos de tarjeta.
 * - La entrega queda validada (y quien la hizo recibe sus flores) cuando el SERVIDOR confirma el pago, no al cerrar una pantalla.
 * - Si el pago falla o se cancela se explica y se puede reintentar; la clave de idempotencia evita cobrar dos veces.
 * - Si el pago se quedó a medias, «Continuar pago» vuelve a mostrar el mismo cobro (el servidor no crea otro).
 * Rutas: GET /retos/aceptaciones/{id}/desglose y POST /retos/aceptaciones/{id}/validar (13.13a).
 * ================================================================ */

private sealed interface PasoCobro {
    data object Preparando : PasoCobro
    data class Resumen(val desglose: DesgloseResponse, val config: ConfigPagosResponse, val aviso: String? = null) : PasoCobro
    data object Creando : PasoCobro
    data object EnHojaDePago : PasoCobro
    data object Confirmando : PasoCobro
    data class Pendiente(
        val pedidoId: String,
        val metodo: MetodoPago,
        val totalCentavos: Int,
        val instrucciones: InstruccionesPago?,
        val venceEn: String?,
        val revisando: Boolean = false,
        val aviso: String? = null
    ) : PasoCobro
    data object Pagado : PasoCobro
    data class SinConfirmar(val aviso: String) : PasoCobro
    data class ConProblema(val titulo: String, val explicacion: String, val puedeReintentar: Boolean) : PasoCobro
}

/**
 * [retomando] = la entrega ya tiene un cobro empezado: no se vuelve a elegir método, se continúa con el mismo.
 * [alCerrar] se llama siempre al cerrar; la pantalla de atrás vuelve a pedir sus retos para mostrar el estado del pago.
 */
@Composable
fun DialogoCobrarEntrega(
    aceptacionId: String,
    seudonimo: String,
    tituloReto: String,
    retomando: Boolean,
    alCerrar: () -> Unit
) {
    val alcance = rememberCoroutineScope()

    var paso by remember { mutableStateOf<PasoCobro>(PasoCobro.Preparando) }
    // una clave por intento de pago: sobrevive a girar la pantalla; reintentar con la misma no cobra dos veces
    var clave by rememberSaveable { mutableStateOf(nuevaClaveDeCompra()) }
    var pedidoId by rememberSaveable { mutableStateOf<String?>(null) }
    var datos by remember { mutableStateOf<Pair<DesgloseResponse, ConfigPagosResponse>?>(null) }

    var metodoElegido by rememberSaveable { mutableStateOf(MetodoPago.TARJETA.clave) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var aceptoSinReembolso by rememberSaveable { mutableStateOf(false) }

    suspend fun preparar() {
        paso = PasoCobro.Preparando
        val config = ComprasRepositorio.config()
        if (config is ResultadoApi.Error) { paso = problemaDeCobro(config, "No pudimos preparar el pago"); return }
        val desglose = RetosPublicadosRepositorio.desglose(aceptacionId)
        if (desglose is ResultadoApi.Error) { paso = problemaDeCobro(desglose, "No pudimos calcular el total"); return }
        val c = (config as ResultadoApi.Exito).datos
        val d = (desglose as ResultadoApi.Exito).datos
        datos = d to c
        val metodos = metodosOfrecidos(d.metodos)
        if (metodos.isEmpty()) {
            paso = PasoCobro.ConProblema(
                "Este pago no está disponible",
                "La recompensa de este reto es menor al mínimo para pagar dentro de la app (\$10.00).",
                puedeReintentar = false
            )
            return
        }
        if (metodoDe(metodoElegido) !in metodos) metodoElegido = metodos.first().clave
        paso = PasoCobro.Resumen(d, c, if (retomando) AVISO_PAGO_EN_CURSO else null)
    }

    // le pregunta al servidor (no a Stripe) si ya confirmó el pago de un cobro con tarjeta
    suspend fun confirmarConElServidor(id: String) {
        paso = PasoCobro.Confirmando
        repeat(CONSULTAS_DE_CONFIRMACION) {
            val r = ComprasRepositorio.estado(id)
            if (r is ResultadoApi.Exito) {
                when (interpretarPedido(r.datos.estado, r.datos.pagado)) {
                    ResultadoPedido.PAGADO -> { Haptica.exito(); paso = PasoCobro.Pagado; return }
                    ResultadoPedido.RECHAZADO -> {
                        clave = claveParaReintentar(clave, ResultadoPedido.RECHAZADO)
                        paso = PasoCobro.ConProblema(
                            "No se pudo completar el pago",
                            "Tu banco o la tarjeta no aprobaron el cobro. No se te cobró. La entrega sigue pendiente: puedes intentar con otra tarjeta o con Google Pay.",
                            puedeReintentar = true
                        )
                        return
                    }
                    ResultadoPedido.CANCELADO, ResultadoPedido.VENCIDO -> {
                        clave = claveParaReintentar(clave, ResultadoPedido.CANCELADO)
                        paso = PasoCobro.ConProblema(
                            "El cobro se canceló",
                            "No se te cobró. La entrega sigue pendiente: puedes aceptarla otra vez para pagar.",
                            puedeReintentar = true
                        )
                        return
                    }
                    ResultadoPedido.ESPERANDO -> Unit
                }
            }
            delay(ESPERA_ENTRE_CONSULTAS_MS)
        }
        paso = PasoCobro.SinConfirmar(
            "Todavía no recibimos la confirmación de tu pago. Si ya te llegó el cargo, no pagues otra vez: " +
                "toca «Revisar de nuevo» en unos segundos."
        )
    }

    // OXXO o transferencia: pregunta al servidor cómo va el cobro. `manual` = tocó el botón
    suspend fun revisarPendiente(actual: PasoCobro.Pendiente, manual: Boolean) {
        fun sigueAbierta() = (paso as? PasoCobro.Pendiente)?.pedidoId == actual.pedidoId
        if (manual) paso = actual.copy(revisando = true, aviso = null)
        val r = ComprasRepositorio.estado(actual.pedidoId)
        if (!sigueAbierta()) return
        when (r) {
            is ResultadoApi.Error ->
                paso = actual.copy(revisando = false, aviso = if (manual) "No pudimos revisar ahora. Inténtalo de nuevo en unos segundos." else actual.aviso)
            is ResultadoApi.Exito -> when (interpretarPedido(r.datos.estado, r.datos.pagado)) {
                ResultadoPedido.PAGADO -> { Haptica.exito(); paso = PasoCobro.Pagado }
                ResultadoPedido.VENCIDO -> {
                    clave = nuevaClaveDeCompra()
                    paso = PasoCobro.ConProblema(
                        "La ficha venció",
                        "No se recibió el pago a tiempo y no se te cobró. La entrega sigue pendiente: puedes aceptarla otra vez para generar otra ficha.",
                        puedeReintentar = true
                    )
                }
                ResultadoPedido.RECHAZADO, ResultadoPedido.CANCELADO -> {
                    clave = nuevaClaveDeCompra()
                    paso = PasoCobro.ConProblema(
                        "Este cobro ya no está activo",
                        "No se te cobró. La entrega sigue pendiente: puedes aceptarla otra vez para pagar.",
                        puedeReintentar = true
                    )
                }
                ResultadoPedido.ESPERANDO -> paso = actual.copy(
                    revisando = false, aviso = null,
                    instrucciones = r.datos.instrucciones?.takeIf { fichaCompleta(it) } ?: actual.instrucciones,
                    venceEn = r.datos.venceEn ?: actual.venceEn
                )
            }
        }
    }

    // qué pasó con la hoja de pago de Stripe. «Completed» NO significa pagado: solo avisa que hay que preguntarle al servidor
    val alTerminarHoja: (PaymentSheetResult) -> Unit = { resultado ->
        val id = pedidoId
        alcance.launch {
            when (resultado) {
                is PaymentSheetResult.Completed -> if (id != null) confirmarConElServidor(id)
                is PaymentSheetResult.Canceled -> {
                    // cerró la hoja sin pagar: el cobro sigue pendiente y reintentar usa la MISMA clave
                    paso = datos?.let { PasoCobro.Resumen(it.first, it.second) } ?: PasoCobro.Preparando
                    if (datos == null) preparar()
                }
                is PaymentSheetResult.Failed -> {
                    val estado = id?.let { ComprasRepositorio.estado(it) }
                    val interpretado = (estado as? ResultadoApi.Exito)?.let { interpretarPedido(it.datos.estado, it.datos.pagado) }
                    if (interpretado == ResultadoPedido.PAGADO) { Haptica.exito(); paso = PasoCobro.Pagado; return@launch }
                    if (interpretado != null) clave = claveParaReintentar(clave, interpretado)
                    paso = PasoCobro.ConProblema(
                        "No se pudo completar el pago",
                        "El pago no pasó. No se te cobró y la entrega sigue pendiente. Revisa los datos de la tarjeta, prueba con otra o usa Google Pay.",
                        puedeReintentar = true
                    )
                }
            }
        }
    }
    val alTerminarActual by rememberUpdatedState(alTerminarHoja)
    val hoja = PaymentSheet.Builder { r -> alTerminarActual(r) }.build()
    val contexto = LocalContext.current

    LaunchedEffect(aceptacionId) { if (datos == null) preparar() }

    // mientras haya una ficha abierta se le pregunta al servidor cada tanto; solo él puede decir que ya se pagó
    val pedidoPendiente = (paso as? PasoCobro.Pendiente)?.pedidoId
    LaunchedEffect(pedidoPendiente) {
        if (pedidoPendiente != null) {
            while (true) {
                delay(INTERVALO_REVISION_FICHA_MS)
                (paso as? PasoCobro.Pendiente)?.let { revisarPendiente(it, manual = false) }
            }
        }
    }

    fun pagar(config: ConfigPagosResponse, metodo: MetodoPago) {
        alcance.launch {
            paso = PasoCobro.Creando
            when (val r = RetosPublicadosRepositorio.validar(aceptacionId, clave, metodo, nombre, correo)) {
                is ResultadoApi.Error -> paso = problemaDeCobro(r, "No pudimos iniciar el pago")
                is ResultadoApi.Exito -> {
                    val v = r.datos
                    // si ya había un cobro empezado, el servidor devuelve ESE (con su método), no el que se eligió ahora
                    val metodoReal = metodoDe(v.metodo) ?: metodo
                    when (pasoDeCobro(v)) {
                        PasoDeCobro.VALIDADA -> { Haptica.exito(); paso = PasoCobro.Pagado }
                        PasoDeCobro.INCOMPLETA -> paso = PasoCobro.ConProblema(
                            "No pudimos preparar el pago",
                            "Inténtalo de nuevo en unos minutos. No se te cobró.",
                            puedeReintentar = true
                        )
                        PasoDeCobro.MOSTRAR_FICHA -> {
                            pedidoId = v.pedidoId
                            paso = PasoCobro.Pendiente(
                                pedidoId = v.pedidoId.orEmpty(), metodo = metodoReal, totalCentavos = v.totalCentavos,
                                instrucciones = v.instrucciones, venceEn = v.venceEn ?: v.instrucciones?.venceEn
                            )
                        }
                        PasoDeCobro.PAGAR_CON_TARJETA -> {
                            pedidoId = v.pedidoId
                            // SOLO la clave publicable: la secreta vive únicamente en el servidor
                            PaymentConfiguration.init(contexto.applicationContext, config.clavePublicable)
                            val ajustes = PaymentSheet.Configuration.Builder("Crisálida")
                                .googlePay(
                                    PaymentSheet.GooglePayConfiguration(
                                        environment = if (config.modo == "prueba") PaymentSheet.GooglePayConfiguration.Environment.Test
                                        else PaymentSheet.GooglePayConfiguration.Environment.Production,
                                        countryCode = "MX",
                                        currencyCode = v.moneda
                                    )
                                )
                                .build()
                            paso = PasoCobro.EnHojaDePago
                            hoja.presentWithPaymentIntent(v.clientSecret.orEmpty(), ajustes)
                        }
                    }
                }
            }
        }
    }

    val ocupado = paso is PasoCobro.Preparando || paso is PasoCobro.Creando || paso is PasoCobro.Confirmando || paso is PasoCobro.EnHojaDePago

    AlertDialog(
        onDismissRequest = { if (!ocupado) alCerrar() },
        properties = DialogProperties(dismissOnBackPress = !ocupado, dismissOnClickOutside = false),
        containerColor = Paleta.superficie,
        title = {
            Text(
                when (val p = paso) {
                    is PasoCobro.Pagado -> "¡Pago confirmado!"
                    is PasoCobro.ConProblema -> p.titulo
                    is PasoCobro.SinConfirmar -> "Seguimos esperando"
                    is PasoCobro.Pendiente -> if (p.metodo == MetodoPago.OXXO) "Tu ficha de OXXO" else "Datos para tu transferencia"
                    else -> "Aceptar y pagar"
                },
                fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.titulo,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {       // se desplaza con texto grande
                when (val p = paso) {
                    is PasoCobro.Preparando -> CargandoCobro("Preparando tu pago…")
                    is PasoCobro.Creando -> CargandoCobro(if (metodoElegido == MetodoPago.TARJETA.clave) "Creando tu cobro…" else "Generando tu ficha…")
                    is PasoCobro.EnHojaDePago -> CargandoCobro("Esperando la hoja de pago…")
                    is PasoCobro.Confirmando -> CargandoCobro("Confirmando tu pago con el servidor…")
                    is PasoCobro.Resumen -> {
                        val metodos = metodosOfrecidos(p.desglose.metodos)
                        val elegido = metodoDe(metodoElegido) ?: metodos.first()
                        TextoCobro("Entrega de $seudonimo en «$tituloReto»", negrita = true)
                        Spacer(Modifier.height(8.dp))
                        // lo más importante, antes de los montos: aceptar COBRA
                        TextoCobro(AVISO_ACEPTAR_COBRA)
                        Spacer(Modifier.height(4.dp))
                        TextoCobro(AVISO_RECHAZAR_NO_COBRA, chico = true)
                        if (p.aviso != null) {
                            Spacer(Modifier.height(6.dp))
                            TextoCobro(p.aviso, chico = true, vivo = true)
                        }
                        Spacer(Modifier.height(12.dp))
                        FilaCobro("Recompensa", p.desglose.precioCentavos)
                        FilaCobro("Comisión de Crisálida (${textoPorcentaje(p.desglose.comisionPorcentaje)})", p.desglose.comisionCentavos)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        FilaCobro("Total", p.desglose.totalCentavos, destacada = true)
                        if (!retomando) {
                            Spacer(Modifier.height(12.dp))
                            SelectorDeMetodo(metodos, elegido) { metodoElegido = it.clave }
                            Spacer(Modifier.height(10.dp))
                            when (elegido) {
                                MetodoPago.OXXO -> FormularioOxxo(
                                    nombre, { nombre = it }, correo, { correo = it }, aceptoSinReembolso, { aceptoSinReembolso = it }
                                )
                                MetodoPago.TARJETA -> TextoCobro(
                                    "Los datos de tu tarjeta los recibe Stripe; Crisálida nunca los ve.", chico = true
                                )
                                MetodoPago.TRANSFERENCIA -> TextoCobro(
                                    "Te daremos una CLABE y una referencia para que transfieras desde tu banco por el monto exacto.", chico = true
                                )
                            }
                            if (!puedePagar(elegido, nombre, correo, aceptoSinReembolso)) {
                                Spacer(Modifier.height(8.dp))
                                TextoCobro("Para continuar con OXXO escribe tu nombre y tu correo, y acepta el aviso.", chico = true, vivo = true)
                            }
                        }
                        if (p.config.modo == "prueba") {
                            Spacer(Modifier.height(8.dp))
                            TextoCobro("Modo de prueba: no se hace ningún cobro real.", chico = true)
                        }
                    }
                    is PasoCobro.Pendiente -> FichaDePago(
                        metodo = p.metodo,
                        totalCentavos = p.totalCentavos,
                        instrucciones = p.instrucciones,
                        venceEn = p.venceEn,
                        estadoTexto = textoEstadoPedido(ResultadoPedido.ESPERANDO),
                        aviso = p.aviso,
                        revisando = p.revisando
                    )
                    is PasoCobro.Pagado -> TextoCobro(textoPagoConfirmado(seudonimo, tituloReto), vivo = true)
                    is PasoCobro.SinConfirmar -> TextoCobro(p.aviso, vivo = true)
                    is PasoCobro.ConProblema -> TextoCobro(p.explicacion, vivo = true)
                }
            }
        },
        confirmButton = {
            when (val p = paso) {
                is PasoCobro.Resumen -> {
                    val elegido = if (retomando) MetodoPago.TARJETA else (metodoDe(metodoElegido) ?: MetodoPago.TARJETA)
                    val total = p.desglose.totalCentavos
                    val texto = when {
                        retomando -> "Continuar con el pago"
                        elegido == MetodoPago.TARJETA -> "Aceptar y pagar ${formatearPesos(total)}"
                        elegido == MetodoPago.OXXO -> "Aceptar y generar ficha de OXXO"
                        else -> "Aceptar y ver datos de transferencia"
                    }
                    val voz = when {
                        retomando -> "Continuar con el pago de ${pesosParaVoz(total)}"
                        elegido == MetodoPago.TARJETA -> "Aceptar la entrega y pagar ${pesosParaVoz(total)}. Esto cobra el reto"
                        else -> "$texto, por ${pesosParaVoz(total)}. Esto cobra el reto"
                    }
                    BotonCobro(texto, descripcion = voz, habilitado = retomando || puedePagar(elegido, nombre, correo, aceptoSinReembolso)) {
                        pagar(p.config, elegido)
                    }
                }
                is PasoCobro.Pendiente -> BotonCobro("Ver si ya se confirmó", habilitado = !p.revisando) {
                    alcance.launch { revisarPendiente(p, manual = true) }
                }
                is PasoCobro.Pagado -> BotonCobro("Listo") { alCerrar() }
                is PasoCobro.SinConfirmar -> BotonCobro("Revisar de nuevo") { pedidoId?.let { id -> alcance.launch { confirmarConElServidor(id) } } }
                is PasoCobro.ConProblema ->
                    if (p.puedeReintentar) BotonCobro("Intentar de nuevo") { alcance.launch { preparar() } }
                    else BotonCobro("Cerrar") { alCerrar() }
                else -> Unit
            }
        },
        dismissButton = {
            when (paso) {
                is PasoCobro.Resumen, is PasoCobro.ConProblema, is PasoCobro.SinConfirmar, is PasoCobro.Pendiente ->
                    TextButton(onClick = alCerrar, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (paso is PasoCobro.Resumen) "Cancelar" else "Cerrar", color = Paleta.titulo, fontFamily = JakartaSansFont)
                    }
                else -> Unit
            }
        }
    )
}

private fun problemaDeCobro(e: ResultadoApi.Error, titulo: String): PasoCobro.ConProblema {
    val texto = when {
        e.sinRespuesta -> "No hay conexión con el servidor. Revisa tu internet e inténtalo otra vez. No se te cobró."
        e.codigoHttp == 503 -> "Los pagos no están disponibles por ahora. Inténtalo más tarde."
        else -> e.mensaje
    }
    return PasoCobro.ConProblema(titulo, texto, puedeReintentar = e.codigoHttp != 403 && e.codigoHttp != 404 && e.codigoHttp != 409)
}

@Composable
private fun CargandoCobro(texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite; contentDescription = texto }
    ) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(12.dp))
        Text(texto, fontFamily = JakartaSansFont, color = Paleta.textoPrincipal)
    }
}

@Composable
private fun TextoCobro(t: String, negrita: Boolean = false, chico: Boolean = false, vivo: Boolean = false) {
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

/** Una fila «nombre … monto»; TalkBack la lee como una sola frase: «Total: 175 pesos con 50 centavos». */
@Composable
private fun FilaCobro(nombre: String, centavos: Int, destacada: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$nombre: ${pesosParaVoz(centavos)}" },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            nombre, fontFamily = JakartaSansFont, fontSize = if (destacada) 17.sp else 15.sp,
            fontWeight = if (destacada) FontWeight.Bold else FontWeight.Normal, color = Paleta.textoPrincipal,
            modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)
        )
        Text(
            formatearPesos(centavos), fontFamily = OutfitFont, fontSize = if (destacada) 17.sp else 15.sp,
            fontWeight = FontWeight.Bold, color = Paleta.textoPrincipal
        )
    }
}

@Composable
private fun BotonCobro(texto: String, descripcion: String? = null, habilitado: Boolean = true, alTocar: () -> Unit) {
    Button(
        onClick = alTocar,
        enabled = habilitado,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Paleta.verdeBoton),
        modifier = Modifier.heightIn(min = 48.dp).then(
            if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier
        )
    ) {
        Text(texto, fontFamily = OutfitFont, fontWeight = FontWeight.Bold, color = Paleta.blancoSuave)
    }
}
