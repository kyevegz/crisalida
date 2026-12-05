package com.example.crisalida.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/*
 * Sugerencia de precio del formulario de producto o servicio (issue 12.5), sin nada de Android para poder probarla.
 * Precio sugerido = insumos + horas × tarifa por hora. La tarifa la entrega el servidor (TARIFA_HORA_BASE, issue 12.6);
 * si no hay conexión o no llega un valor válido, se usan $75 por hora.
 * La sugerencia NUNCA se escribe sola en el precio final: la vendedora decide con el botón «Usar sugerencia».
 */

const val TARIFA_HORA_RESPALDO = 75.0

/** La tarifa del servidor si es un número mayor a 0 y razonable; si no, el respaldo de $75. */
fun tarifaHoraValida(tarifa: Double?): Double =
    if (tarifa != null && tarifa.isFinite() && tarifa > 0.0 && tarifa <= PUB_PRECIO_MAX) tarifa else TARIFA_HORA_RESPALDO

data class SugerenciaPrecio(val insumos: Double, val horas: Double, val tarifaHora: Double) {
    /** Insumos + horas × tarifa, en centavos exactos. */
    val total: Double get() = round((insumos + horas * tarifaHora) * 100.0) / 100.0
}

/**
 * La sugerencia para lo escrito en insumos y horas (en blanco vale 0), o null si no hay nada que sugerir:
 * los dos en cero, o alguno no es un número (el formulario ya avisa del error en ese campo).
 */
fun calcularSugerenciaPrecio(insumosTexto: String, horasTexto: String, tarifaHora: Double): SugerenciaPrecio? {
    val insumos = if (insumosTexto.isBlank()) 0.0 else numeroDeTexto(insumosTexto) ?: return null
    val horas = if (horasTexto.isBlank()) 0.0 else numeroDeTexto(horasTexto) ?: return null
    if (insumos <= 0.0 && horas <= 0.0) return null
    return SugerenciaPrecio(insumos, horas, tarifaHoraValida(tarifaHora))
}

/** Qué decirle cuando todavía no hay sugerencia. */
fun mensajeSinSugerencia(insumosTexto: String, horasTexto: String): String {
    val hayError = (insumosTexto.isNotBlank() && numeroDeTexto(insumosTexto) == null) ||
            (horasTexto.isNotBlank() && numeroDeTexto(horasTexto) == null)
    return if (hayError) "Revisa los insumos y las horas: solo van números."
    else "Escribe tus insumos y las horas que le dedicas para ver una sugerencia de precio."
}

/** 100 → «100», 1.5 → «1.5», 1.25 → «1.25» (sin ceros de sobra). */
fun numeroCorto(valor: Double): String =
    BigDecimal(valor).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** «$1,250.00» */
fun textoDinero(valor: Double): String = "$" + String.format(Locale.US, "%,.2f", valor)

/** «$75/h» */
fun textoTarifaHora(tarifa: Double): String = "$" + numeroCorto(tarifa) + "/h"

/** Cómo se calculó: «Insumos $100.00 + 2 h × $75/h». Solo menciona lo que la vendedora escribió. */
fun textoDesgloseSugerencia(s: SugerenciaPrecio): String {
    val partes = mutableListOf<String>()
    if (s.insumos > 0.0) partes.add("Insumos " + textoDinero(s.insumos))
    if (s.horas > 0.0) partes.add(numeroCorto(s.horas) + " h × " + textoTarifaHora(s.tarifaHora))
    return partes.joinToString(" + ")
}

/** Lo que se escribe en el campo del precio al tocar «Usar sugerencia»: «250.00». */
fun textoPrecioParaCampo(s: SugerenciaPrecio): String = String.format(Locale.US, "%.2f", s.total)

/** ¿El precio escrito ya es la sugerencia? (para no ofrecer el botón de más) */
fun yaUsaLaSugerencia(precioTexto: String, s: SugerenciaPrecio): Boolean {
    val precio = numeroDeTexto(precioTexto) ?: return false
    return abs(precio - s.total) < 0.005
}