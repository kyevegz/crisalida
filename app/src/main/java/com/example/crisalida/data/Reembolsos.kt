package com.example.crisalida.data

import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// Reembolsos (issue 13.10b). La compradora pide el reembolso desde «Mis compras» y ve cómo va; la vendedora ve que hay uno en curso.
// Las reglas (plazos, OXXO, montos) las decide el servidor: la app solo las muestra y no calcula nada de dinero.

data class SolicitudResumen(
    @SerializedName("id") val id: String? = null,
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("motivo_rechazo") val motivoRechazo: String? = null,
    @SerializedName("reembolsado_centavos") val reembolsadoCentavos: Int? = null
)

data class CompraItem(
    @SerializedName("pedido_id") val pedidoId: String,
    @SerializedName("publicacion") val publicacion: String? = null,
    @SerializedName("vendedora") val vendedora: String? = null,
    @SerializedName("pedido_estado") val pedidoEstado: String? = null,
    @SerializedName("pago_estado") val pagoEstado: String? = null,
    @SerializedName("metodo") val metodo: String? = null,
    @SerializedName("precio_centavos") val precioCentavos: Int = 0,
    @SerializedName("comision_centavos") val comisionCentavos: Int = 0,
    @SerializedName("total_centavos") val totalCentavos: Int = 0,
    @SerializedName("pagado_en") val pagadoEn: String? = null,
    @SerializedName("puede_solicitar") val puedeSolicitar: Boolean = false,
    @SerializedName("motivo_no") val motivoNo: String? = null,
    @SerializedName("motivos_vigentes") val motivosVigentes: List<String> = emptyList(),
    @SerializedName("arrepentimiento_hasta") val arrepentimientoHasta: String? = null,
    @SerializedName("falta_de_entrega_hasta") val faltaDeEntregaHasta: String? = null,
    @SerializedName("solicitud") val solicitud: SolicitudResumen? = null
)

data class MisComprasResponse(
    @SerializedName("compras") val compras: List<CompraItem> = emptyList()
)

data class SolicitudReembolsoRequest(
    @SerializedName("motivo") val motivo: String,
    @SerializedName("detalle") val detalle: String? = null
)

data class SolicitudReembolsoResponse(
    @SerializedName("reembolso_id") val reembolsoId: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("motivo") val motivo: String? = null
)

data class VentaConReembolso(
    @SerializedName("pedido_id") val pedidoId: String,
    @SerializedName("publicacion") val publicacion: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("en_curso") val enCurso: Boolean = false,
    @SerializedName("precio_centavos") val precioCentavos: Int = 0,
    @SerializedName("causa") val causa: String? = null,
    @SerializedName("descuento_centavos") val descuentoCentavos: Int? = null,
    @SerializedName("solicitado_en") val solicitadoEn: String? = null,
    @SerializedName("resuelto_en") val resueltoEn: String? = null
)

data class VentasConReembolsoResponse(
    @SerializedName("ventas") val ventas: List<VentaConReembolso> = emptyList()
)

/** Los dos motivos que acepta el servidor, con las palabras con las que se los mostramos a la compradora. */
enum class MotivoReembolso(val clave: String, val titulo: String, val descripcion: String) {
    ARREPENTIMIENTO("arrepentimiento", "Me arrepentí de la compra", "Se te devuelve el precio; la comisión de Crisálida no se devuelve."),
    FALTA_DE_ENTREGA("falta_de_entrega", "No recibí el producto o servicio", "Se te devuelve todo lo que pagaste, comisión incluida.")
}

fun motivoDe(clave: String?): MotivoReembolso? = MotivoReembolso.entries.firstOrNull { it.clave == clave }

/** Los motivos que se pueden elegir ahora, en el orden fijo de la app (el servidor ya quitó los que están fuera de plazo). */
fun motivosDisponibles(vigentes: List<String>): List<MotivoReembolso> =
    MotivoReembolso.entries.filter { it.clave in vigentes }

const val DETALLE_MAXIMO = 500

/** Lo que escribió en «cuéntanos más»: sin espacios de sobra, máximo 500 letras, y null si quedó vacío. */
fun limpiarDetalle(texto: String): String? = texto.trim().take(DETALLE_MAXIMO).ifBlank { null }

/** El nombre del estado de la solicitud tal como lo lee la compradora (siempre con texto, no solo con color). */
fun textoEstadoSolicitud(estado: String?): String = when (estado) {
    "solicitado" -> "En revisión"
    "aprobado" -> "Aprobada, haciendo el reembolso"
    "reembolsado" -> "Aprobada y reembolsada"
    "rechazado" -> "Rechazada"
    else -> "En revisión"
}

/** Frase corta que explica el estado; si se rechazó, incluye el motivo que escribió el equipo. */
fun explicacionSolicitud(solicitud: SolicitudResumen, metodo: String? = null): String = when (solicitud.estado) {
    "rechazado" -> {
        val motivo = solicitud.motivoRechazo?.trim().orEmpty()
        if (motivo.isEmpty()) "Tu solicitud no se aprobó." else "Tu solicitud no se aprobó. Motivo: $motivo"
    }
    "reembolsado" -> {
        val monto = solicitud.reembolsadoCentavos?.let { " Te devolvimos ${formatearPesos(it)}." }.orEmpty()
        val espera = if (metodo == "transferencia") " Las transferencias pueden tardar hasta 5 días hábiles en llegar a tu cuenta." else ""
        "Tu reembolso ya se hizo.$monto$espera"
    }
    "aprobado" -> "Aprobamos tu solicitud y estamos haciendo el reembolso."
    else -> "Estamos revisando tu solicitud. Te avisamos aquí cuando tenga respuesta."
}

/** ¿Hay una solicitud que todavía no termina? Mientras tanto no se puede pedir otra. */
fun solicitudEnCurso(solicitud: SolicitudResumen?): Boolean = solicitud?.estado == "solicitado" || solicitud?.estado == "aprobado"

/** ¿Hay que mostrar el botón «Pedir reembolso»? Solo si el servidor dice que se puede y quedan motivos vigentes. */
fun mostrarBotonReembolso(compra: CompraItem): Boolean = compra.puedeSolicitar && motivosDisponibles(compra.motivosVigentes).isNotEmpty()

/**
 * Por qué NO se puede pedir el reembolso, en palabras de la compradora. null si sí se puede o si ya hay solicitud
 * (en ese caso se muestra su estado). Si el servidor no dio razón, se usa una genérica.
 */
fun razonSinReembolso(compra: CompraItem): String? {
    if (mostrarBotonReembolso(compra)) return null
    if (solicitudEnCurso(compra.solicitud) || compra.solicitud?.estado == "reembolsado") return null   // ahí ya se muestra su estado
    if (compra.metodo == "oxxo") return "Los pagos en OXXO no se pueden reembolsar."
    return compra.motivoNo?.takeIf { it.isNotBlank() } ?: "Este pedido ya no se puede reembolsar."
}

/** «viernes 11 de diciembre» (hora de la Ciudad de México) para los plazos; null si no se puede leer. Usa SimpleDateFormat por Android 7. */
fun textoFechaCorta(iso: String?, zona: TimeZone = TimeZone.getTimeZone("America/Mexico_City")): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val sinFraccion = iso.trim().replace(Regex("\\.\\d+"), "")
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(sinFraccion) ?: return null
        SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "MX")).apply { timeZone = zona }.format(entrada)
    } catch (e: Exception) {
        null
    }
}

/** Hasta cuándo puede pedir cada motivo, para decírselo antes de que se le pase. */
fun textoPlazos(compra: CompraItem): String? {
    val partes = mutableListOf<String>()
    if (MotivoReembolso.ARREPENTIMIENTO.clave in compra.motivosVigentes)
        textoFechaCorta(compra.arrepentimientoHasta)?.let { partes += "por arrepentimiento, hasta el $it" }
    if (MotivoReembolso.FALTA_DE_ENTREGA.clave in compra.motivosVigentes)
        textoFechaCorta(compra.faltaDeEntregaHasta)?.let { partes += "por falta de entrega, hasta el $it" }
    return if (partes.isEmpty()) null else "Puedes pedirlo " + partes.joinToString(" y ") + "."
}

/** Lo que lee TalkBack de una tarjeta de compra, en una sola frase. */
fun resumenCompraParaVoz(compra: CompraItem): String {
    val partes = mutableListOf(compra.publicacion ?: "Compra", "pagaste ${pesosParaVoz(compra.totalCentavos)}")
    compra.vendedora?.takeIf { it.isNotBlank() }?.let { partes += "de $it" }
    compra.solicitud?.let { partes += "reembolso: ${textoEstadoSolicitud(it.estado)}" }
    return partes.joinToString(", ")
}

/** Texto de la tarjeta de la vendedora para cada venta con reembolso. */
fun textoEstadoVenta(venta: VentaConReembolso): String =
    if (venta.estado == "reembolsado") "Reembolsada" else "Reembolso en curso"

fun explicacionVenta(venta: VentaConReembolso): String = when {
    venta.estado == "reembolsado" && (venta.descuentoCentavos ?: 0) > 0 ->
        "Se devolvió el pago a la compradora. Te descontaremos ${formatearPesos(venta.descuentoCentavos ?: 0)} de tu próximo pago."
    venta.estado == "reembolsado" -> "Se devolvió el pago a la compradora. No se te descuenta nada."
    else -> "La compradora pidió un reembolso. Mientras se revisa, este pago no se te transfiere."
}

/** El servidor responde 409 con la razón cuando ya no se puede (plazo, OXXO, otra solicitud); se muestra tal cual. */
fun mensajeDeErrorReembolso(error: ResultadoApi.Error): String = when {
    error.sinConexion -> "No hay internet. Revisa tu conexión e inténtalo de nuevo."
    error.codigoHttp == 404 -> "No encontramos ese pedido."
    else -> error.mensaje
}

object ReembolsosRepositorio {
    suspend fun misCompras(): ResultadoApi<MisComprasResponse> =
        llamarApi { RetrofitCliente.api.misCompras() }

    suspend fun solicitar(pedidoId: String, motivo: MotivoReembolso, detalle: String): ResultadoApi<SolicitudReembolsoResponse> =
        llamarApi(avisarLento = false) {
            RetrofitCliente.api.pedirReembolso(pedidoId, SolicitudReembolsoRequest(motivo.clave, limpiarDetalle(detalle)))
        }

    suspend fun ventasConReembolso(): ResultadoApi<VentasConReembolsoResponse> =
        llamarApi { RetrofitCliente.api.ventasConReembolso() }
}
