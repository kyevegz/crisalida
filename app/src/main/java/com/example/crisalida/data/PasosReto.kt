package com.example.crisalida.data

import java.util.Calendar
import java.util.TimeZone

/*
 * Reglas del formulario de reto por pasos (issue 12.3) sin nada de Android, para probarlas con pruebas unitarias.
 * Paso 1: qué necesitas (título, categoría, descripción; la foto es opcional).
 * Paso 2: recompensa, día y hora límite.
 * Paso 3: revisar y publicar.
 * Son las mismas reglas que el formulario tenía en una sola pantalla; el servidor valida lo mismo.
 */

const val TOTAL_PASOS_RETO = 3

const val RETO_TITULO_MIN = 5
const val RETO_DESCRIPCION_MIN = 20
const val RETO_RECOMPENSA_MIN = 10.0
const val RETO_RECOMPENSA_MAX = 5000.0
const val RETO_PLAZO_MIN_MS = 3_600_000L               // una hora
const val RETO_PLAZO_MAX_MS = 60L * 86_400_000L        // 60 días

data class DatosReto(
    val titulo: String = "",
    val categoriaId: Int? = null,
    val descripcion: String = "",
    val recompensa: String = "",
    val fechaMillis: Long? = null,   // día elegido: medianoche UTC, como lo da el selector de fecha
    val hora: Int? = null,
    val minuto: Int? = null
)

/** El selector de día da la medianoche UTC del día elegido; con la hora se arma el momento en la zona del teléfono. */
fun limiteDelRetoMillis(diaUtcMillis: Long, hora: Int, minuto: Int, zona: TimeZone = TimeZone.getDefault()): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = diaUtcMillis }
    return Calendar.getInstance(zona).apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), hora, minuto, 0)
    }.timeInMillis
}

/**
 * Lo que falta o está mal en [paso], con mensajes en español claro (la clave es el campo: titulo, categoria,
 * descripcion, recompensa, fecha, hora). Vacío = el paso está completo. El paso 3 (revisar) incluye los errores de
 * los pasos 1 y 2, porque no se puede publicar con algo pendiente.
 */
fun erroresDelPasoReto(paso: Int, d: DatosReto, ahoraMillis: Long, zona: TimeZone = TimeZone.getDefault()): Map<String, String> {
    val e = linkedMapOf<String, String>()
    if (paso == 1 || paso >= TOTAL_PASOS_RETO) {
        val largoTitulo = d.titulo.trim().length
        if (largoTitulo == 0) e["titulo"] = "Escribe el título: mínimo $RETO_TITULO_MIN caracteres."
        else if (largoTitulo < RETO_TITULO_MIN) e["titulo"] = "Al título le ${faltan(RETO_TITULO_MIN - largoTitulo)} (mínimo $RETO_TITULO_MIN)."
        if (d.categoriaId == null) e["categoria"] = "Elige una categoría."
        val largoDescripcion = d.descripcion.trim().length
        if (largoDescripcion == 0) e["descripcion"] = "Escribe la descripción: mínimo $RETO_DESCRIPCION_MIN caracteres."
        else if (largoDescripcion < RETO_DESCRIPCION_MIN) e["descripcion"] = "A la descripción le ${faltan(RETO_DESCRIPCION_MIN - largoDescripcion)} (mínimo $RETO_DESCRIPCION_MIN)."
    }
    if (paso == 2 || paso >= TOTAL_PASOS_RETO) {
        val monto = d.recompensa.toDoubleOrNull()
        if (monto == null) e["recompensa"] = "Escribe la recompensa: entre \$10 y \$5,000 MXN."
        else if (monto < RETO_RECOMPENSA_MIN) e["recompensa"] = "La recompensa es muy baja: el mínimo es \$10 MXN."
        else if (monto > RETO_RECOMPENSA_MAX) e["recompensa"] = "La recompensa es muy alta: el máximo es \$5,000 MXN."
        val f = d.fechaMillis
        val h = d.hora
        val m = d.minuto
        if (f == null) e["fecha"] = "Elige el día límite (toca «Seleccionar día»)."
        if (h == null || m == null) e["hora"] = "Elige la hora límite (toca «Seleccionar hora»)."
        if (f != null && h != null && m != null) {
            val limite = limiteDelRetoMillis(f, h, m, zona)
            if (limite < ahoraMillis + RETO_PLAZO_MIN_MS) e["fecha"] = "El plazo debe ser al menos una hora después de ahora: elige una hora más tarde o un día posterior."
            else if (limite > ahoraMillis + RETO_PLAZO_MAX_MS) e["fecha"] = "El plazo no puede ser a más de 60 días: elige un día más cercano."
        }
    }
    return e
}

/** «Siguiente» solo se habilita cuando el paso actual está completo y válido. */
fun puedeAvanzarReto(paso: Int, d: DatosReto, ahoraMillis: Long, zona: TimeZone = TimeZone.getDefault()): Boolean =
    paso < TOTAL_PASOS_RETO && erroresDelPasoReto(paso, d, ahoraMillis, zona).isEmpty()

/** Primer paso (1 o 2) que tiene algo pendiente, o null si todo está listo para publicar. */
fun primerPasoConErroresReto(d: DatosReto, ahoraMillis: Long, zona: TimeZone = TimeZone.getDefault()): Int? = when {
    erroresDelPasoReto(1, d, ahoraMillis, zona).isNotEmpty() -> 1
    erroresDelPasoReto(2, d, ahoraMillis, zona).isNotEmpty() -> 2
    else -> null
}

fun pasoSiguienteReto(paso: Int): Int = (paso + 1).coerceAtMost(TOTAL_PASOS_RETO)
fun pasoAnteriorReto(paso: Int): Int = (paso - 1).coerceAtLeast(1)

/** Un paso guardado en un borrador siempre queda entre 1 y el último. */
fun pasoValidoReto(paso: Int): Int = paso.coerceIn(1, TOTAL_PASOS_RETO)

fun nombreDelPasoReto(paso: Int): String = when (paso) {
    1 -> "Qué necesitas"
    2 -> "Recompensa y plazo"
    else -> "Revisa y publica"
}

fun textoIndicadorPasoReto(paso: Int, total: Int = TOTAL_PASOS_RETO): String = "Paso $paso de $total"

/** ¿Hay algo escrito que valga la pena guardar como borrador? */
fun hayContenidoParaBorradorReto(d: DatosReto): Boolean =
    d.titulo.isNotBlank() || d.descripcion.isNotBlank() || d.recompensa.isNotBlank()

/** «le falta 1 carácter» / «le faltan 4 caracteres». */
private fun faltan(n: Int): String = if (n == 1) "falta 1 carácter" else "faltan $n caracteres"
