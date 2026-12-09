package com.example.crisalida.data

import com.google.gson.annotations.SerializedName
import java.net.URI

/* ================================================================
 * Cobros de la vendedora (issue 13.5b): su cuenta de Stripe para recibir dinero.
 * Crisálida NO guarda ni muestra datos de identidad: Stripe los pide en su propia página.
 * El servidor solo dice si tiene cuenta y en qué punto va (issue 13.5a).
 * ================================================================ */

/** Los tres estados que ve la vendedora. Salen del `estado` del servidor: sin_verificar, pendiente o verificada. */
enum class EstadoCobros { SIN_ACTIVAR, EN_REVISION, ACTIVOS }

/** Respuesta de GET /pagos/cuenta. */
data class CuentaCobrosResponse(
    @SerializedName("tiene_cuenta") val tieneCuenta: Boolean = false,
    val estado: String = "sin_verificar",
    @SerializedName("puede_recibir_dinero") val puedeRecibirDinero: Boolean = false
)

/** Respuesta de POST /pagos/cuenta/enlace. `enlace` viene vacío si la cuenta ya está verificada. */
data class EnlaceCobrosResponse(
    @SerializedName("tiene_cuenta") val tieneCuenta: Boolean = false,
    val estado: String = "sin_verificar",
    @SerializedName("puede_recibir_dinero") val puedeRecibirDinero: Boolean = false,
    val enlace: String? = null,
    @SerializedName("expira_en") val expiraEn: String? = null
)

/** Traduce el estado del servidor al de la pantalla. Cualquier valor desconocido cuenta como «sin activar» (lo más prudente). */
fun estadoCobrosDe(estado: String?, puedeRecibirDinero: Boolean = false): EstadoCobros = when {
    puedeRecibirDinero || estado == "verificada" -> EstadoCobros.ACTIVOS
    estado == "pendiente" -> EstadoCobros.EN_REVISION
    else -> EstadoCobros.SIN_ACTIVAR
}

/** Lo que dice la tarjeta en cada estado. `boton` es null cuando no hay nada que hacer (cobros activos). */
data class TextosCobros(val etiqueta: String, val detalle: String, val boton: String?)

fun textosCobros(estado: EstadoCobros, tieneCuenta: Boolean): TextosCobros = when (estado) {
    EstadoCobros.SIN_ACTIVAR -> TextosCobros(
        etiqueta = "Sin activar",
        detalle = "Para que te podamos pagar lo que vendas, Stripe, nuestro socio de pagos, necesita verificar tu identidad. " +
                "Te pedirá tus datos reales y una cuenta bancaria. Crisálida no los ve ni los guarda, y las demás usuarias solo ven tu seudónimo. " +
                "Puedes seguir publicando, pero todavía no se te podrá pagar.",
        boton = if (tieneCuenta) "Continuar registro" else "Activar cobros"
    )
    EstadoCobros.EN_REVISION -> TextosCobros(
        etiqueta = "En revisión",
        detalle = "Stripe está revisando tus datos y puede pedirte algo más. Mientras tanto puedes seguir publicando, " +
                "pero todavía no se te podrá pagar.",
        boton = "Continuar registro"
    )
    EstadoCobros.ACTIVOS -> TextosCobros(
        etiqueta = "Activos",
        detalle = "Tu cuenta quedó verificada: ya se te puede pagar lo que vendas. Tus datos los guarda Stripe y siguen sin mostrarse a otras usuarias.",
        boton = null
    )
}

/**
 * La tarjeta «Cobros» del Perfil solo se ve mientras hay algo que hacer (activarlos o terminar el registro).
 * Con los cobros activos desaparece del Perfil; el estado se sigue viendo en Configuración (issue 15.1b).
 */
fun mostrarTarjetaCobros(estado: EstadoCobros): Boolean = estado != EstadoCobros.ACTIVOS

/** Lo que dice la fila «Cobros» de Configuración debajo de la etiqueta de estado. Siempre dice dónde se activan. */
fun textoFilaCobros(estado: EstadoCobros): String = when (estado) {
    EstadoCobros.SIN_ACTIVAR -> "Todavía no se te puede pagar. Actívalos desde tu Perfil."
    EstadoCobros.EN_REVISION -> "Stripe está revisando tus datos. Puedes seguir el registro desde tu Perfil."
    EstadoCobros.ACTIVOS -> "Tu cuenta está verificada: ya se te puede pagar lo que vendas."
}

/** Si el servidor responde con estos códigos los pagos están apagados (503) o la sesión no es de vendedora (403): la tarjeta no se muestra. */
fun cobrosNoDisponibles(codigoHttp: Int): Boolean = codigoHttp == 503 || codigoHttp == 403

/**
 * Solo se abren enlaces https de Stripe (stripe.com y sus subdominios, como connect.stripe.com).
 * Es una segunda barrera: aunque el servidor devolviera otra cosa, la app no la abre.
 */
fun esEnlaceDeStripe(enlace: String?): Boolean {
    if (enlace.isNullOrBlank()) return false
    return try {
        val uri = URI(enlace.trim())
        val host = uri.host?.lowercase() ?: return false
        uri.scheme.equals("https", ignoreCase = true) && (host == "stripe.com" || host.endsWith(".stripe.com"))
    } catch (e: Exception) {
        false
    }
}

object CobrosRepositorio {
    suspend fun miEstado(): ResultadoApi<CuentaCobrosResponse> = llamarApi { RetrofitCliente.api.miCuentaDeCobros() }

    /** Crea la cuenta (si no la tiene) y pide un enlace NUEVO al registro de Stripe. El enlace sirve una sola vez y caduca. */
    suspend fun pedirEnlace(): ResultadoApi<EnlaceCobrosResponse> = llamarApi { RetrofitCliente.api.enlaceDeCobros() }
}