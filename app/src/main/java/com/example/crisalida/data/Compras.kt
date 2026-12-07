package com.example.crisalida.data

import com.google.gson.annotations.SerializedName
import java.util.Locale
import java.util.UUID

/* ================================================================
 * Compra con tarjeta o Google Pay (issue 13.7b).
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

data class CompraRequest(
    @SerializedName("publicacion_id") val publicacionId: String,
    @SerializedName("metodo") val metodo: String = "tarjeta"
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
    @SerializedName("client_secret") val clientSecret: String = ""
)

/** GET /pagos/compras/{pedido_id}: `pagado` solo es true cuando el SERVIDOR ya confirmó el pago. */
data class EstadoCompraResponse(
    @SerializedName("pedido_id") val pedidoId: String = "",
    @SerializedName("estado") val estado: String = "pendiente",
    @SerializedName("pago_estado") val pagoEstado: String = "pendiente",
    @SerializedName("total_centavos") val totalCentavos: Int = 0,
    @SerializedName("pagado") val pagado: Boolean = false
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

/** Qué significa el estado del pedido que informa el servidor. Solo `PAGADO` se muestra como éxito. */
enum class ResultadoPedido { PAGADO, ESPERANDO, RECHAZADO, CANCELADO }

fun interpretarPedido(estado: String?, pagado: Boolean): ResultadoPedido = when {
    pagado || estado == "entregado" || estado == "completado" -> ResultadoPedido.PAGADO
    estado == "fallido" -> ResultadoPedido.RECHAZADO
    estado == "cancelado" || estado == "vencido" || estado == "reembolsado" -> ResultadoPedido.CANCELADO
    else -> ResultadoPedido.ESPERANDO         // pendiente o desconocido: no se dice que pagó
}

/**
 * Qué clave usar al reintentar. Si el pedido sigue pendiente (por ejemplo, cerró la hoja de pago) se reutiliza la MISMA:
 * el servidor devuelve el mismo pedido y no cobra dos veces. Si el pedido ya quedó fallido o cancelado, se empieza uno nuevo.
 */
fun claveParaReintentar(claveActual: String, resultado: ResultadoPedido): String =
    if (resultado == ResultadoPedido.RECHAZADO || resultado == ResultadoPedido.CANCELADO) nuevaClaveDeCompra() else claveActual

/** Un identificador nuevo por intento de compra: reintentar con el MISMO no cobra dos veces; una compra nueva usa otro. */
fun nuevaClaveDeCompra(): String = UUID.randomUUID().toString()

/** Cuántas veces y cada cuánto se le pregunta al servidor si ya confirmó el pago, antes de decir «seguimos esperando». */
const val CONSULTAS_DE_CONFIRMACION = 15
const val ESPERA_ENTRE_CONSULTAS_MS = 2_000L

object ComprasRepositorio {
    suspend fun config(): ResultadoApi<ConfigPagosResponse> = llamarApi { RetrofitCliente.api.configPagos() }

    suspend fun desglose(publicacionId: String): ResultadoApi<DesgloseResponse> =
        llamarApi { RetrofitCliente.api.desglosePago(publicacionId) }

    /** Crea (o recupera, si la clave ya se usó) el pedido y el cobro. Un reintento con la misma clave no cobra dos veces. */
    suspend fun comprar(publicacionId: String, clave: String): ResultadoApi<CompraResponse> =
        llamarApi(avisarLento = false) { RetrofitCliente.api.comprar(CompraRequest(publicacionId), clave) }

    suspend fun estado(pedidoId: String): ResultadoApi<EstadoCompraResponse> =
        llamarApi(avisarLento = false) { RetrofitCliente.api.estadoDeCompra(pedidoId) }

    suspend fun cancelar(pedidoId: String): ResultadoApi<CompraCanceladaResponse> =
        llamarApi(avisarLento = false) { RetrofitCliente.api.cancelarCompra(pedidoId) }
}
