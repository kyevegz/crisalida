package com.example.crisalida.data

import android.content.Context
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/* ================================================================
 * Compra con tarjeta o Google Pay (issue 13.7b), OXXO y transferencia (issue 13.8b).
 * La app SOLO usa la clave PUBLICABLE de Stripe y nunca ve datos de tarjeta: los captura la hoja de pago de Stripe.
 * Los montos viajan en CENTAVOS (enteros) y la app no calcula nada: muestra lo que manda el servidor (issue 13.6).
 * ================================================================ */

// ---------- lo que responde el servidor (todos los campos llevan @SerializedName: así la versión release no los renombra)

/** GET /pagos/config: lo único de Stripe que la app necesita. La clave SECRETA nunca sale del servidor. */
data class ConfigPagosResponse(
    @SerializedName("modo") val modo: String = "prueba",
    @SerializedName("clave_publicable") val clavePublicable: String = ""
)

/** GET /pagos/desglose/{publicacion_id}: lo que pagaría la compradora. */
data class DesgloseResponse(
    @SerializedName("publicacion_id") val publicacionId: String = "",
    @SerializedName("moneda") val moneda: String = "MXN",
    @SerializedName("precio_centavos") val precioCentavos: Int = 0,
    @SerializedName("comision_centavos") val comisionCentavos: Int = 0,
    @SerializedName("comision_porcentaje") val comisionPorcentaje: Double = 0.0,
    @SerializedName("total_centavos") val totalCentavos: Int = 0,
    @SerializedName("metodos") val metodos: List<String> = emptyList()
)

/**
 * `nombre` y `correo` solo se mandan con OXXO (Stripe los pide para emitir la ficha). Van al servidor y de ahí a Stripe;
 * Crisálida no los guarda. Con otro método quedan en null y Gson no los envía.
 */
data class CompraRequest(
    @SerializedName("publicacion_id") val publicacionId: String,
    @SerializedName("metodo") val metodo: String = "tarjeta",
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("correo") val correo: String? = null
)

/**
 * La ficha de OXXO o las instrucciones de transferencia, tal como las manda el servidor (13.8a).
 * OXXO: `referencia`, `url` (página de Stripe con el código de barras) y `venceEn`.
 * Transferencia: `clabe`, `banco`, `referencia` y `url`.
 */
data class InstruccionesPago(
    @SerializedName("tipo") val tipo: String = "",
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("vence_en") val venceEn: String? = null,
    @SerializedName("clabe") val clabe: String? = null,
    @SerializedName("banco") val banco: String? = null
)

/** POST /pagos/compras: el pedido ya está creado (pendiente) y `clientSecret` abre la hoja de pago de Stripe. */
data class CompraResponse(
    @SerializedName("pedido_id") val pedidoId: String = "",
    @SerializedName("pago_id") val pagoId: String = "",
    @SerializedName("payment_intent_id") val paymentIntentId: String = "",
    @SerializedName("moneda") val moneda: String = "MXN",
    @SerializedName("precio_centavos") val precioCentavos: Int = 0,
    @SerializedName("comision_centavos") val comisionCentavos: Int = 0,
    @SerializedName("total_centavos") val totalCentavos: Int = 0,
    @SerializedName("client_secret") val clientSecret: String = "",
    // 13.8a: solo en OXXO y transferencia (con tarjeta quedan vacíos)
    @SerializedName("metodo") val metodo: String = "tarjeta",
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("vence_en") val venceEn: String? = null,
    @SerializedName("instrucciones") val instrucciones: InstruccionesPago? = null
)

/** GET /pagos/compras/{pedido_id}: `pagado` solo es true cuando el SERVIDOR ya confirmó el pago. */
data class EstadoCompraResponse(
    @SerializedName("pedido_id") val pedidoId: String = "",
    @SerializedName("estado") val estado: String = "pendiente",
    @SerializedName("pago_estado") val pagoEstado: String = "pendiente",
    @SerializedName("total_centavos") val totalCentavos: Int = 0,
    @SerializedName("pagado") val pagado: Boolean = false,
    // 13.8a: mientras una ficha espera el pago, el servidor vuelve a mandarla
    @SerializedName("metodo") val metodo: String = "tarjeta",
    @SerializedName("vence_en") val venceEn: String? = null,
    @SerializedName("instrucciones") val instrucciones: InstruccionesPago? = null
)

data class CompraCanceladaResponse(
    @SerializedName("pedido_id") val pedidoId: String = "",
    @SerializedName("estado") val estado: String = ""
)

// ---------- reglas puras (se prueban sin celular)

/** 27000 → «$270.00», 123450 → «$1,234.50». Sin depender del idioma del teléfono. */
fun formatearPesos(centavos: Int): String {
    val signo = if (centavos < 0) "-" else ""
    val abs = kotlin.math.abs(centavos.toLong())
    return signo + "$" + String.format(Locale.US, "%,d.%02d", abs / 100, abs % 100)
}

/** Para TalkBack: 27050 → «270 pesos con 50 centavos», 100 → «1 peso». */
fun pesosParaVoz(centavos: Int): String {
    val abs = kotlin.math.abs(centavos.toLong())
    val pesos = abs / 100
    val cent = abs % 100
    val parte = if (pesos == 1L) "1 peso" else "$pesos pesos"
    return when {
        cent == 0L -> parte
        else -> "$parte con $cent centavos"
    }
}

/** 8.0 → «8 %», 8.5 → «8.5 %». */
fun textoPorcentaje(porcentaje: Double): String {
    val texto = if (porcentaje == Math.floor(porcentaje)) porcentaje.toLong().toString()
    else String.format(Locale.US, "%.2f", porcentaje).trimEnd('0').trimEnd('.')
    return "$texto %"
}

/**
 * Qué significa el estado del pedido que informa el servidor. Solo `PAGADO` se muestra como éxito.
 * `VENCIDO` es una ficha de OXXO o de transferencia que nadie pagó a tiempo.
 */
enum class ResultadoPedido { PAGADO, ESPERANDO, RECHAZADO, CANCELADO, VENCIDO }

fun interpretarPedido(estado: String?, pagado: Boolean): ResultadoPedido = when {
    pagado || estado == "entregado" || estado == "completado" -> ResultadoPedido.PAGADO
    estado == "fallido" -> ResultadoPedido.RECHAZADO
    estado == "vencido" -> ResultadoPedido.VENCIDO
    estado == "cancelado" || estado == "reembolsado" -> ResultadoPedido.CANCELADO
    else -> ResultadoPedido.ESPERANDO         // pendiente o desconocido: no se dice que pagó
}

/**
 * Qué clave usar al reintentar. Si el pedido sigue pendiente (por ejemplo, cerró la hoja de pago) se reutiliza la MISMA:
 * el servidor devuelve el mismo pedido y no cobra dos veces. Si el pedido ya quedó fallido o cancelado, se empieza uno nuevo.
 */
fun claveParaReintentar(claveActual: String, resultado: ResultadoPedido): String =
    if (resultado == ResultadoPedido.RECHAZADO || resultado == ResultadoPedido.CANCELADO || resultado == ResultadoPedido.VENCIDO) nuevaClaveDeCompra() else claveActual

/** Un identificador nuevo por intento de compra: reintentar con el MISMO no cobra dos veces; una compra nueva usa otro. */
fun nuevaClaveDeCompra(): String = UUID.randomUUID().toString()

// ---------- métodos de pago (13.8b)

/** Los métodos que sabe usar la app, en el orden en que se muestran. */
enum class MetodoPago(val clave: String, val nombre: String, val descripcion: String) {
    TARJETA("tarjeta", "Tarjeta o Google Pay", "Se confirma al instante"),
    OXXO("oxxo", "OXXO", "Pagas en efectivo en una tienda OXXO. No se reembolsa. Se confirma al siguiente día hábil"),
    TRANSFERENCIA("transferencia", "Transferencia bancaria (SPEI)", "Pagas desde tu banco. Se confirma en hasta 1 día hábil");

    /** Se paga después y no con la hoja de Stripe: OXXO y transferencia. */
    val esDiferido: Boolean get() = this != TARJETA
}

/**
 * Los métodos que se ofrecen: SOLO los que el servidor permite para ese monto (`metodos` del desglose, que sigue las reglas de 13.6).
 * La app no decide por su cuenta: una clave que no conoce se ignora, y si la lista viene vacía no se ofrece ninguno.
 */
fun metodosOfrecidos(clavesDelServidor: List<String>): List<MetodoPago> =
    MetodoPago.entries.filter { it.clave in clavesDelServidor }

fun metodoDe(clave: String?): MetodoPago? = MetodoPago.entries.firstOrNull { it.clave == clave }

/** Aviso que se muestra ANTES de pagar con OXXO (regla del equipo: Stripe no permite reembolsar OXXO). */
const val AVISO_SIN_REEMBOLSO = "Los pagos en OXXO no se reembolsan. Si crees que podrías necesitar que te devuelvan el dinero, elige tarjeta o transferencia."
const val CONFIRMACION_SIN_REEMBOLSO = "Entiendo que un pago en OXXO no se reembolsa"

/** Nombre para la ficha de OXXO: de 1 a 100 caracteres (igual que el servidor). */
fun nombreValidoParaOxxo(nombre: String): Boolean = nombre.trim().length in 1..100

private val CORREO = Regex("^[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]+$")

/** Correo para la ficha de OXXO: la misma regla sencilla que el servidor (algo@dominio.ext, sin espacios). */
fun correoValidoParaOxxo(correo: String): Boolean = correo.trim().let { it.length <= 254 && CORREO.matches(it) }

/** ¿Se puede pedir ya la ficha? Para OXXO hacen falta nombre, correo válidos y que haya aceptado el aviso. */
fun puedePagar(metodo: MetodoPago, nombre: String, correo: String, aceptoSinReembolso: Boolean): Boolean = when (metodo) {
    MetodoPago.OXXO -> nombreValidoParaOxxo(nombre) && correoValidoParaOxxo(correo) && aceptoSinReembolso
    else -> true
}

// ---------- la ficha

/** 29160 → «291.60»: el monto exacto para pegarlo en la app del banco (sin «$» ni comas). */
fun montoParaCopiar(centavos: Int): String = String.format(Locale.US, "%d.%02d", centavos / 100, centavos % 100)

/** «12345678901234» → «1234 5678 9012 34»: se lee y se compara mejor. Lo que se copia al portapapeles va SIN espacios. */
fun formatearReferencia(texto: String): String = texto.filter { !it.isWhitespace() }.chunked(4).joinToString(" ")

/** Para TalkBack: «1234 5678» → «1 2 3 4, 5 6 7 8», así lee dígito por dígito y no «mil doscientos treinta y cuatro». */
fun referenciaParaVoz(texto: String): String =
    texto.filter { !it.isWhitespace() }.chunked(4).joinToString(", ") { it.toList().joinToString(" ") }

/** ¿La ficha trae lo mínimo para pagar? */
fun fichaCompleta(i: InstruccionesPago?): Boolean {
    if (i == null) return false
    return when (i.tipo) {
        "oxxo" -> !i.referencia.isNullOrBlank()
        "transferencia" -> !i.clabe.isNullOrBlank() && !i.referencia.isNullOrBlank()
        else -> false
    }
}

/**
 * «2026-12-12T05:59:00.123456+00:00» → «viernes 11 de diciembre a las 23:59» (hora de la Ciudad de México, que es la de OXXO).
 * null si el texto no se puede leer. Usa SimpleDateFormat (no java.time) porque la app admite Android 7.
 */
fun textoVencimiento(iso: String?, zona: TimeZone = TimeZone.getTimeZone("America/Mexico_City")): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val sinFraccion = iso.trim().replace(Regex("\\.\\d+"), "")
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(sinFraccion) ?: return null
        SimpleDateFormat("EEEE d 'de' MMMM 'a las' HH:mm", Locale("es", "MX")).apply { timeZone = zona }.format(entrada)
    } catch (e: Exception) {
        null
    }
}

/** El nombre del estado del pedido tal como lo lee la compradora. */
fun textoEstadoPedido(resultado: ResultadoPedido): String = when (resultado) {
    ResultadoPedido.PAGADO -> "Pagado"
    ResultadoPedido.ESPERANDO -> "Pendiente de pago"
    ResultadoPedido.VENCIDO -> "Vencido"
    ResultadoPedido.RECHAZADO -> "Rechazado"
    ResultadoPedido.CANCELADO -> "Cancelado"
}

/** Qué hacer al abrir «Comprar» si ya había una ficha pendiente guardada para este artículo. */
enum class AlAbrir { EMPEZAR, MOSTRAR_PENDIENTE, YA_PAGADO, FICHA_VENCIDA }

fun decidirAlAbrir(estado: EstadoCompraResponse?): AlAbrir {
    if (estado == null) return AlAbrir.EMPEZAR
    return when (interpretarPedido(estado.estado, estado.pagado)) {
        ResultadoPedido.PAGADO -> AlAbrir.YA_PAGADO
        ResultadoPedido.VENCIDO -> AlAbrir.FICHA_VENCIDA
        ResultadoPedido.ESPERANDO ->
            // una compra con tarjeta que se quedó a medias NO se retoma: se empieza de nuevo (la anterior se cancela sola)
            if (metodoDe(estado.metodo)?.esDiferido == true) AlAbrir.MOSTRAR_PENDIENTE else AlAbrir.EMPEZAR
        else -> AlAbrir.EMPEZAR
    }
}

/** Cada cuánto se le pregunta al servidor si ya se confirmó una ficha mientras la pantalla está abierta. */
const val INTERVALO_REVISION_FICHA_MS = 15_000L

/**
 * Guarda EN EL TELÉFONO qué pedido de OXXO o transferencia está pendiente para cada artículo, para volver a mostrar su ficha
 * si cierra la pantalla (y no generar otra por error). Solo guarda ids: ni nombre, ni correo, ni la referencia.
 */
object ComprasPendientes {
    private const val ARCHIVO = "crisalida_compras_pendientes"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun leer(context: Context, publicacionId: String): String? = prefs(context).getString(publicacionId, null)

    fun guardar(context: Context, publicacionId: String, pedidoId: String) {
        prefs(context).edit().putString(publicacionId, pedidoId).apply()
    }

    fun borrar(context: Context, publicacionId: String) {
        prefs(context).edit().remove(publicacionId).apply()
    }
}

/** Cuántas veces y cada cuánto se le pregunta al servidor si ya confirmó el pago, antes de decir «seguimos esperando». */
const val CONSULTAS_DE_CONFIRMACION = 15
const val ESPERA_ENTRE_CONSULTAS_MS = 2_000L

object ComprasRepositorio {
    suspend fun config(): ResultadoApi<ConfigPagosResponse> = llamarApi { RetrofitCliente.api.configPagos() }

    suspend fun desglose(publicacionId: String): ResultadoApi<DesgloseResponse> =
        llamarApi { RetrofitCliente.api.desglosePago(publicacionId) }

    /** Crea (o recupera, si la clave ya se usó) el pedido y el cobro. Un reintento con la misma clave no cobra dos veces. */
    suspend fun comprar(
        publicacionId: String,
        clave: String,
        metodo: MetodoPago = MetodoPago.TARJETA,
        nombre: String? = null,
        correo: String? = null
    ): ResultadoApi<CompraResponse> = llamarApi(avisarLento = false) {
        // el nombre y el correo solo viajan con OXXO
        val esOxxo = metodo == MetodoPago.OXXO
        RetrofitCliente.api.comprar(
            CompraRequest(
                publicacionId, metodo.clave,
                nombre = if (esOxxo) nombre?.trim() else null,
                correo = if (esOxxo) correo?.trim() else null
            ),
            clave
        )
    }

    suspend fun estado(pedidoId: String): ResultadoApi<EstadoCompraResponse> =
        llamarApi(avisarLento = false) { RetrofitCliente.api.estadoDeCompra(pedidoId) }

    suspend fun cancelar(pedidoId: String): ResultadoApi<CompraCanceladaResponse> =
        llamarApi(avisarLento = false) { RetrofitCliente.api.cancelarCompra(pedidoId) }
}
