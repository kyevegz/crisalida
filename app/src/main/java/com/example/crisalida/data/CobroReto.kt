package com.example.crisalida.data

import com.google.gson.annotations.SerializedName

/* ================================================================
 * Pagar un reto con recompensa al validar la entrega (issue 13.13b). El servidor (13.13a) cobra al validar:
 *   GET  /retos/aceptaciones/{id}/desglose   recompensa + comisión + total y los métodos permitidos (no crea nada)
 *   POST /retos/aceptaciones/{id}/validar    crea el cobro y responde «pendiente_de_pago» con lo necesario para pagar
 *   GET  /pagos/compras/{pedido_id}          en qué va el pago (el mismo de 13.7b y 13.8b)
 * La entrega pasa a «validado» (y quien lo hizo recibe sus flores) hasta que el SERVIDOR confirma el pago: la app nunca lo da por hecho.
 * Montos en CENTAVOS; la app no calcula nada, muestra lo que manda el servidor. Todo lo de aquí se prueba sin celular.
 * ================================================================ */

const val ESTADO_PENDIENTE_DE_PAGO = "pendiente_de_pago"

/** Cuerpo de POST /retos/aceptaciones/{id}/validar. `nombre` y `correo` solo se mandan con OXXO (igual que una compra). */
data class CobroRetoRequest(
    @SerializedName("metodo") val metodo: String = "tarjeta",
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("correo") val correo: String? = null
)

/** ¿El reto se cobra al validar? Igual que el servidor: la recompensa en centavos es mayor que cero. */
fun esRetoConRecompensa(compensacion: Double): Boolean = Math.round(compensacion * 100.0) > 0L

/** Qué hacer con la respuesta de «validar». */
enum class PasoDeCobro { VALIDADA, PAGAR_CON_TARJETA, MOSTRAR_FICHA, INCOMPLETA }

fun pasoDeCobro(r: ValidacionEntregaResponse): PasoDeCobro {
    if (r.estado == "validado") return PasoDeCobro.VALIDADA
    if (r.estado != ESTADO_PENDIENTE_DE_PAGO) return PasoDeCobro.INCOMPLETA
    return when (metodoDe(r.metodo) ?: MetodoPago.TARJETA) {
        MetodoPago.TARJETA -> if (!r.clientSecret.isNullOrBlank() && !r.pedidoId.isNullOrBlank()) PasoDeCobro.PAGAR_CON_TARJETA else PasoDeCobro.INCOMPLETA
        else -> if (fichaCompleta(r.instrucciones) && !r.pedidoId.isNullOrBlank()) PasoDeCobro.MOSTRAR_FICHA else PasoDeCobro.INCOMPLETA
    }
}

// ---------- textos de la pantalla de pago

const val AVISO_ACEPTAR_COBRA =
    "Al aceptar la entrega se cobra la recompensa más la comisión de Crisálida. " +
        "Quien hizo el reto recibe la recompensa completa y sus flores cuando se confirme tu pago."

const val AVISO_RECHAZAR_NO_COBRA = "Si prefieres pedir cambios, usa «Rechazar»: eso no cobra nada."

const val AVISO_PAGO_EN_CURSO = "Ya empezaste este pago. Puedes continuar donde lo dejaste: no se cobra dos veces."

/** Lo que dice el botón de la entrega: con recompensa «aceptar» cobra, así que la palabra «pagar» va a la vista. */
fun textoBotonAceptar(compensacion: Double, cobro: String?): String = when {
    !esRetoConRecompensa(compensacion) -> "Validar"
    cobro == "pendiente" -> "Continuar pago"
    else -> "Aceptar y pagar"
}

/** Lo que lee TalkBack en ese botón. */
fun descripcionBotonAceptar(compensacion: Double, cobro: String?, seudonimo: String): String = when {
    !esRetoConRecompensa(compensacion) -> "Validar la entrega de $seudonimo"
    cobro == "pendiente" -> "Continuar con el pago de la entrega de $seudonimo"
    else -> "Aceptar la entrega de $seudonimo y pagar la recompensa. Esto cobra el reto"
}

// ---------- en qué va el pago de un reto

enum class TonoDeCobro { PENDIENTE, PROBLEMA, PAGADO, LIBERADO }

data class EstadoDeCobro(val titulo: String, val explicacion: String, val tono: TonoDeCobro)

/**
 * El estado del pago de una entrega, para mostrarlo. `cobro` es el estado del pedido que manda el servidor
 * (`GET /retos/publicados`): pendiente · fallido · vencido · cancelado (aún sin pagar) · entregado (pagado, en custodia)
 * · completado (liberado a quien lo hizo) · reembolsado. null = no hay nada que mostrar (reto sin recompensa o sin cobro).
 */
fun estadoDeCobro(estadoEntrega: String, cobro: String?): EstadoDeCobro? {
    if (cobro.isNullOrBlank()) return null
    return when (cobro) {
        "pendiente" -> EstadoDeCobro(
            "Pago pendiente",
            "La entrega queda validada cuando se confirme tu pago.",
            TonoDeCobro.PENDIENTE
        )
        "fallido", "vencido", "cancelado" ->
            if (estadoEntrega == "entregado") EstadoDeCobro(
                "El pago no se completó",
                "No se te cobró. Toca «Aceptar y pagar» para intentarlo otra vez.",
                TonoDeCobro.PROBLEMA
            ) else null
        "entregado" -> EstadoDeCobro(
            "Pagado",
            "Tu pago está en custodia. Se libera a quien hizo el reto en los próximos días.",
            TonoDeCobro.PAGADO
        )
        "completado" -> EstadoDeCobro(
            "Liberado",
            "El pago ya se liberó a quien hizo el reto.",
            TonoDeCobro.LIBERADO
        )
        "reembolsado" -> EstadoDeCobro(
            "Reembolsado",
            "Este pago se devolvió.",
            TonoDeCobro.PROBLEMA
        )
        else -> null
    }
}

/** Para el resumen del reto: el estado del pago de la entrega que cuenta (entregada o validada). */
fun estadoDeCobroDelReto(entregas: List<AceptacionPublicadaDto>): EstadoDeCobro? =
    entregas.filter { it.estado == "entregado" || it.estado == "validado" }
        .firstNotNullOfOrNull { estadoDeCobro(it.estado, it.cobro) }

/** Texto corto para TalkBack: «Pago: Pagado. Tu pago está en custodia…». */
fun descripcionDeCobro(e: EstadoDeCobro): String = "Pago: ${e.titulo}. ${e.explicacion}"

/** Mensaje de lo que pasó cuando el pedido ya está pagado (se muestra al confirmar el servidor). */
fun textoPagoConfirmado(seudonimo: String, tituloReto: String): String =
    "Tu pago se confirmó. La entrega de $seudonimo en «$tituloReto» quedó validada y ella recibe sus flores para Lilu. " +
        "El dinero queda en custodia de Crisálida y se libera a quien hizo el reto en los próximos días."
