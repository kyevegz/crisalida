package com.example.crisalida.data

/*
 * Reglas del formulario de producto o servicio por pasos (issue 12.4), sin nada de Android para poder probarlas.
 * Paso 1: qué ofreces (tipo, fotos, título, categoría, descripción).
 * Paso 2: precio (insumos, horas, sugerencia y precio final).
 * Paso 3: entrega (producto) o modalidad (servicio) y zona.
 * Paso 4: revisar y publicar.
 * Son los límites que ya valida el servidor (título 3 a 120, descripción hasta 1000, precio mayor a 0 y hasta 100,000,
 * insumos y horas con dos decimales, zona hasta 80, dirección hasta 200); aquí se avisa antes, con palabras claras.
 */

const val TOTAL_PASOS_PUBLICACION = 4

const val PUB_TITULO_MIN = 3
const val PUB_TITULO_MAX = 120
const val PUB_DESCRIPCION_MAX = 1000
const val PUB_PRECIO_MAX = 100_000.0
const val PUB_HORAS_MAX = 999.0
const val PUB_ZONA_MAX = 80
const val PUB_PUNTO_MAX = 200

const val TIPO_PRODUCTO = 0
const val TIPO_SERVICIO = 1

/** Lo escrito en el formulario tal cual está en pantalla (los números como texto). */
data class DatosPublicacion(
    val tipo: Int = TIPO_PRODUCTO,
    val categoria: String? = null,
    val titulo: String = "",
    val descripcion: String = "",
    val costoInsumos: String = "",
    val horas: String = "",
    val precio: String = "",
    val zona: String = "",
    val puntoEntrega: String = ""
)

/** Número escrito con punto o coma decimal; null si no es un número sencillo (sin letras, signos ni exponentes). */
fun numeroDeTexto(texto: String): Double? {
    val t = texto.trim().replace(',', '.')
    if (!Regex("^(\\d+\\.?\\d*|\\.\\d+)$").matches(t)) return null
    return t.toDoubleOrNull()
}

private fun decimales(texto: String): Int {
    val t = texto.trim().replace(',', '.')
    val punto = t.indexOf('.')
    return if (punto < 0) 0 else t.length - punto - 1
}

private fun faltan(n: Int): String = if (n == 1) "falta 1 carácter" else "faltan $n caracteres"

/**
 * Lo que falta o está mal en [paso], en español claro (la clave es el campo: titulo, categoria, descripcion,
 * insumos, horas, precio, zona, punto). Vacío = el paso está completo. El paso 4 (revisar) junta los de los pasos 1 a 3.
 */
fun erroresDelPasoPublicacion(paso: Int, d: DatosPublicacion): Map<String, String> {
    val e = linkedMapOf<String, String>()
    if (paso == 1 || paso >= TOTAL_PASOS_PUBLICACION) {
        val largo = d.titulo.trim().length
        if (largo == 0) e["titulo"] = "Escribe el título de tu publicación: mínimo $PUB_TITULO_MIN caracteres."
        else if (largo < PUB_TITULO_MIN) e["titulo"] = "Al título le ${faltan(PUB_TITULO_MIN - largo)} (mínimo $PUB_TITULO_MIN)."
        else if (largo > PUB_TITULO_MAX) e["titulo"] = "El título puede tener hasta $PUB_TITULO_MAX caracteres: quita ${largo - PUB_TITULO_MAX}."
        if (d.categoria.isNullOrBlank()) e["categoria"] = "Elige una categoría."
        val largoDescripcion = d.descripcion.trim().length
        if (largoDescripcion > PUB_DESCRIPCION_MAX) {
            e["descripcion"] = "La descripción puede tener hasta $PUB_DESCRIPCION_MAX caracteres: quita ${largoDescripcion - PUB_DESCRIPCION_MAX}."
        }
    }
    if (paso == 2 || paso >= TOTAL_PASOS_PUBLICACION) {
        val precio = numeroDeTexto(d.precio)
        if (d.precio.isBlank()) e["precio"] = "Escribe el precio final de tu publicación."
        else if (precio == null) e["precio"] = "Escribe el precio solo con números, por ejemplo 150 o 150.50."
        else if (precio <= 0.0) e["precio"] = "El precio debe ser mayor a cero."
        else if (precio > PUB_PRECIO_MAX) e["precio"] = "El precio no puede pasar de \$100,000 MXN."
        else if (decimales(d.precio) > 2) e["precio"] = "El precio puede tener hasta 2 decimales."

        if (d.costoInsumos.isNotBlank()) {
            val insumos = numeroDeTexto(d.costoInsumos)
            if (insumos == null) e["insumos"] = "Escribe los insumos solo con números, por ejemplo 120 o 120.50."
            else if (insumos > PUB_PRECIO_MAX) e["insumos"] = "Los insumos no pueden pasar de \$100,000."
            else if (decimales(d.costoInsumos) > 2) e["insumos"] = "Los insumos pueden tener hasta 2 decimales."
        }
        if (d.horas.isNotBlank()) {
            val horas = numeroDeTexto(d.horas)
            if (horas == null) e["horas"] = "Escribe las horas solo con números, por ejemplo 1.5."
            else if (horas > PUB_HORAS_MAX) e["horas"] = "Las horas no pueden pasar de 999."
            else if (decimales(d.horas) > 2) e["horas"] = "Las horas pueden tener hasta 2 decimales."
        }
    }
    if (paso == 3 || paso >= TOTAL_PASOS_PUBLICACION) {
        if (d.zona.trim().length > PUB_ZONA_MAX) e["zona"] = "La zona pública puede tener hasta $PUB_ZONA_MAX caracteres."
        if (d.puntoEntrega.trim().length > PUB_PUNTO_MAX) e["punto"] = "La dirección puede tener hasta $PUB_PUNTO_MAX caracteres."
    }
    return e
}

/** «Siguiente» solo se habilita cuando el paso actual está completo y válido. */
fun puedeAvanzarPublicacion(paso: Int, d: DatosPublicacion): Boolean =
    paso < TOTAL_PASOS_PUBLICACION && erroresDelPasoPublicacion(paso, d).isEmpty()

/** Primer paso (1 a 3) con algo pendiente, o null si todo está listo para publicar. */
fun primerPasoConErroresPublicacion(d: DatosPublicacion): Int? =
    (1 until TOTAL_PASOS_PUBLICACION).firstOrNull { erroresDelPasoPublicacion(it, d).isNotEmpty() }

fun pasoSiguientePublicacion(paso: Int): Int = (paso + 1).coerceAtMost(TOTAL_PASOS_PUBLICACION)
fun pasoAnteriorPublicacion(paso: Int): Int = (paso - 1).coerceAtLeast(1)

/** Un paso guardado en un borrador siempre queda entre 1 y el último (los borradores viejos no tienen paso: 1). */
fun pasoValidoPublicacion(paso: Int): Int = paso.coerceIn(1, TOTAL_PASOS_PUBLICACION)

fun nombreDelPasoPublicacion(paso: Int, tipo: Int): String = when (paso) {
    1 -> "Qué ofreces"
    2 -> "Precio"
    3 -> if (tipo == TIPO_PRODUCTO) "Entrega y zona" else "Modalidad y zona"
    else -> "Revisa y publica"
}

fun textoIndicadorPasoPublicacion(paso: Int, total: Int = TOTAL_PASOS_PUBLICACION): String = "Paso $paso de $total"

/** ¿Hay algo escrito que valga la pena guardar como borrador? (lo mismo que ya pedía el borrador de productos) */
fun hayContenidoParaBorradorPublicacion(d: DatosPublicacion): Boolean =
    d.titulo.isNotBlank() || d.descripcion.isNotBlank() || d.precio.isNotBlank()

fun nombreEsquemaCobro(cobro: Int): String = when (cobro) { 1 -> "Por hora"; 2 -> "Servicio fijo"; else -> "Por diseño" }

/** Cómo se entrega el producto o dónde se da el servicio, con las mismas palabras de las opciones del formulario. */
fun nombreOpcionEntrega(tipo: Int, opcionEntrega: Int, modalidadServicio: Int): String =
    if (tipo == TIPO_PRODUCTO) when (opcionEntrega) {
        1 -> "Recoger en domicilio"
        2 -> "Guía ciega prepago (paquetería)"
        else -> "Bajo encargo previo (tiempo artesanal)"
    } else when (modalidadServicio) {
        1 -> "Atención en casa de la vendedora"
        else -> "Servicio a domicilio de la compradora"
    }
