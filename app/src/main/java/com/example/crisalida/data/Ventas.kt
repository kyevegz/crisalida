package com.example.crisalida.data

import com.google.gson.annotations.SerializedName

/* ================================================================
 * «Mis ventas» de la vendedora (issue 15.6b): sus ventas por grupo, con el estado de cada una y, si hubo, su reembolso.
 * Lo trae el servidor (GET /pagos/ventas, 15.1a). La respuesta no trae nada de la compradora.
 * Reglas y textos sin nada de Android para poder probarlos.
 * ================================================================ */

data class ReembolsoDeVenta(
    @SerializedName("estado") val estado: String? = null,          // solicitado, aprobado, rechazado o reembolsado
    @SerializedName("en_curso") val enCurso: Boolean = false,
    @SerializedName("causa") val causa: String? = null,
    @SerializedName("solicitado_en") val solicitadoEn: String? = null,
    @SerializedName("resuelto_en") val resueltoEn: String? = null
)

data class VentaItem(
    @SerializedName("pedido_id") val pedidoId: String,
    @SerializedName("tipo") val tipo: String = "publicacion",
    @SerializedName("publicacion") val publicacion: String? = null,
    @SerializedName("grupo") val grupo: String = "",
    @SerializedName("estado") val estado: String = "",
    @SerializedName("precio_centavos") val precioCentavos: Int? = null,
    @SerializedName("comision_centavos") val comisionCentavos: Int? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("pagado_en") val pagadoEn: String? = null,
    @SerializedName("retenido_hasta") val retenidoHasta: String? = null,
    @SerializedName("liberado_en") val liberadoEn: String? = null,
    @SerializedName("reembolso") val reembolso: ReembolsoDeVenta? = null
)

data class ResumenVentas(
    @SerializedName("por_pagar") val porPagar: Int = 0,
    @SerializedName("en_curso") val enCurso: Int = 0,
    @SerializedName("concluidas") val concluidas: Int = 0,
    @SerializedName("reembolsadas") val reembolsadas: Int = 0,
    @SerializedName("sin_efecto") val sinEfecto: Int = 0,
    @SerializedName("total") val total: Int = 0
)

data class MisVentasResponse(
    @SerializedName("resumen") val resumen: ResumenVentas = ResumenVentas(),
    @SerializedName("ventas") val ventas: List<VentaItem> = emptyList(),
    @SerializedName("hay_mas") val hayMas: Boolean = false
)

/** Los filtros de la pestaña. [clave] es lo que se manda al servidor en `?grupo=` (null = todas). */
enum class GrupoVenta(val clave: String?, val titulo: String) {
    TODAS(null, "Todas"),
    EN_CURSO("en_curso", "En curso"),
    CONCLUIDAS("concluidas", "Concluidas"),
    REEMBOLSADAS("reembolsadas", "Reembolsadas"),
    POR_PAGAR("por_pagar", "Por pagar"),
    SIN_EFECTO("sin_efecto", "Sin efecto")
}

fun cuantasEnGrupo(resumen: ResumenVentas, grupo: GrupoVenta): Int = when (grupo) {
    GrupoVenta.TODAS -> resumen.total
    GrupoVenta.EN_CURSO -> resumen.enCurso
    GrupoVenta.CONCLUIDAS -> resumen.concluidas
    GrupoVenta.REEMBOLSADAS -> resumen.reembolsadas
    GrupoVenta.POR_PAGAR -> resumen.porPagar
    GrupoVenta.SIN_EFECTO -> resumen.sinEfecto
}

/** «En curso (2)»: el filtro con cuántas ventas tiene; sin resumen todavía, solo el nombre. */
fun etiquetaFiltroVenta(resumen: ResumenVentas?, grupo: GrupoVenta): String =
    if (resumen == null) grupo.titulo else "${grupo.titulo} (${cuantasEnGrupo(resumen, grupo)})"

/** La etiqueta de estado de una venta. Un reembolso abierto o hecho manda sobre el estado del pedido. */
fun etiquetaEstadoVenta(venta: VentaItem): String = when {
    venta.reembolso?.enCurso == true -> "Reembolso en curso"
    venta.reembolso?.estado == "reembolsado" || venta.grupo == "reembolsadas" -> "Reembolsada"
    venta.grupo == "por_pagar" -> "Por pagar"
    venta.grupo == "en_curso" -> "En curso"
    venta.grupo == "concluidas" -> "Concluida"
    venta.estado == "cancelado" -> "Cancelada"
    venta.estado == "vencido" -> "Vencida"
    venta.estado == "fallido" -> "Con error de pago"
    else -> "Sin efecto"
}

/**
 * Qué le pasa al dinero de esta venta, en palabras de la vendedora.
 * [descuentoCentavos] es lo que se le descontará por un reembolso hecho (viene de GET /pagos/ventas/reembolsos).
 */
fun explicacionDeVenta(venta: VentaItem, descuentoCentavos: Int? = null): String = when {
    venta.reembolso?.enCurso == true ->
        "La compradora pidió un reembolso. Mientras se revisa, este pago no se te transfiere."
    venta.reembolso?.estado == "reembolsado" || venta.grupo == "reembolsadas" ->
        if ((descuentoCentavos ?: 0) > 0)
            "Se devolvió el pago a la compradora. Te descontaremos ${formatearPesos(descuentoCentavos ?: 0)} de tu próximo pago."
        else "Se devolvió el pago a la compradora. No se te descuenta nada."
    venta.grupo == "por_pagar" -> "Esperando a que la compradora pague."
    venta.grupo == "en_curso" ->
        textoFechaCorta(venta.retenidoHasta)?.let { "Ya se pagó. Te lo transferimos a partir del $it." } ?: "Ya se pagó. Todavía no se te transfiere."
    venta.grupo == "concluidas" ->
        "Pago transferido a ti" + (textoFechaCorta(venta.liberadoEn)?.let { " el $it" } ?: "") + "."
    venta.estado == "cancelado" -> "Se canceló antes de que se pagara."
    venta.estado == "vencido" -> "Venció sin que se pagara."
    venta.estado == "fallido" -> "El pago no se pudo completar."
    else -> "Esta venta no se completó."
}

/** Una sola frase para TalkBack: qué es, cuánto, cómo va y qué pasa con el dinero. */
fun resumenVentaParaVoz(venta: VentaItem, descuentoCentavos: Int? = null): String {
    val nombre = venta.publicacion ?: if (venta.tipo == "reto") "Reto" else "Venta"
    val monto = venta.precioCentavos?.let { ", ${pesosParaVoz(it)}" } ?: ""
    return "$nombre$monto, ${etiquetaEstadoVenta(venta)}. ${explicacionDeVenta(venta, descuentoCentavos)}"
}

/** Frase de arriba de la lista: «Tienes 6 ventas.» */
fun textoTotalVentas(resumen: ResumenVentas): String = when (resumen.total) {
    0 -> "Todavía no tienes ventas."
    1 -> "Tienes 1 venta."
    else -> "Tienes ${resumen.total} ventas."
}

/** Texto cuando un filtro no tiene nada. */
fun textoSinVentas(grupo: GrupoVenta): String =
    if (grupo == GrupoVenta.TODAS)
        "Aún no tienes ventas. Cuando alguien compre una publicación tuya, aquí verás cómo va su pago."
    else "No hay ventas en «${grupo.titulo}»."

object VentasRepositorio {
    /** [desde] = cuántas ventas ya se tienen (para pedir las siguientes). */
    suspend fun mias(grupo: GrupoVenta, desde: Int = 0): ResultadoApi<MisVentasResponse> =
        llamarApi { RetrofitCliente.api.misVentas(grupo.clave, LIMITE_VENTAS, desde) }

    const val LIMITE_VENTAS = 30
}