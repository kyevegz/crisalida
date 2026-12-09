package com.example.crisalida.data

/* ================================================================
 * Las 4 categorías de Configuración (issue 15.4b), sin nada de Android para poder probarlas.
 * Configuración es una lista corta; cada categoría abre su propia pantalla en «configuracion/<id>».
 * ================================================================ */

enum class CategoriaConfiguracion(val id: String, val titulo: String, val resumen: String) {
    SEGURIDAD("seguridad", "Seguridad y privacidad", "Bloqueo por inactividad, capturas de pantalla y lo que compartes."),
    CUENTA("cuenta", "Cuenta y datos", "Tu cuenta, tus cobros y lo que se guarda en este teléfono."),
    APARIENCIA("apariencia", "Apariencia y accesibilidad", "Tamaño de letra, modo de pantalla, sonidos, vibración y control por voz."),
    AYUDA("ayuda", "Ayuda", "Líneas de ayuda, respirar con Lilu y cómo contactarnos.");

    /** Ruta de navegación de esta categoría. */
    val ruta: String get() = "$PREFIJO_RUTA${id}"

    companion object {
        /** Inicio de la ruta de cualquier categoría; también lo usa ReglaRecientes para protegerlas. */
        const val PREFIJO_RUTA = "configuracion/"

        /** La categoría con ese id, o null si no existe (la ruta se escribió mal). */
        fun deId(id: String?): CategoriaConfiguracion? = values().firstOrNull { it.id == id }
    }
}