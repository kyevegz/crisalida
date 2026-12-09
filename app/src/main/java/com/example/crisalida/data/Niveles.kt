package com.example.crisalida.data

/* ================================================================
 * Textos de la pantalla «¿Cómo subo de nivel?» (issue 15.2b), sin nada de Android para poder probarlos.
 * ================================================================ */

/** Lo que pide un nivel: el primero no pide nada. */
fun textoRequisitoNivel(actividadesRequeridas: Int): String = when (actividadesRequeridas) {
    0 -> "al empezar"
    1 -> "1 actividad"
    else -> "$actividadesRequeridas actividades"
}

/** Cuánto falta para el siguiente nivel, o el aviso de nivel máximo. */
fun textoProximoNivel(nivel: NivelInfo): String =
    if (nivel.siguienteNombre != null && nivel.actividadesSiguiente != null)
        "Próximo nivel: ${nivel.siguienteNombre} • ${nivel.actividades}/${nivel.actividadesSiguiente} actividades"
    else "¡Llegaste al nivel máximo!"

/** El nombre de un nivel en la lista; el de la usuaria lleva «(tú)». */
fun textoNivelEnLista(nivel: Int, nombre: String, esActual: Boolean): String =
    "Nivel $nivel · $nombre" + if (esActual) "  (tú)" else ""

/** La nota de flores del final: solo si el servidor dijo cuántas flores da subir de nivel. */
fun textoFloresPorSubir(flores: Int?): String =
    "Lo demás (publicar, registrar tus emociones, cuidar a Lilu) no sube de nivel, pero sí te da flores 🌸 para Lilu." +
            (flores?.let { " Y cada vez que subes de nivel, ¡ganas $it flores de regalo!" } ?: "")