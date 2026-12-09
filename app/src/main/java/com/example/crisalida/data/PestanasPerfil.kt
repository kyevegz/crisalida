package com.example.crisalida.data

/* ================================================================
 * Pestañas del Perfil de la vendedora (issue 15.5b), sin nada de Android para poder probarlas.
 * Se ven con el mismo componente que las de la compradora (la seleccionada en magenta).
 * ================================================================ */

enum class PestanaVendedora(val titulo: String) {
    PORTAFOLIO("Portafolio"),
    BORRADORES("Mis borradores"),
    VENTAS("Mis ventas")   // 15.6b
}

/** Lo que dice cada pestaña; la de borradores lleva cuántos hay si hay alguno. */
fun etiquetaPestanaVendedora(pestana: PestanaVendedora, borradores: Int): String =
    if (pestana == PestanaVendedora.BORRADORES && borradores > 0) "${pestana.titulo} ($borradores)" else pestana.titulo