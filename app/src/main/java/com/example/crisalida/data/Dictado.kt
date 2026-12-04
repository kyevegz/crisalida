package com.example.crisalida.data

/*
 * Reglas del dictado por voz (issue 10.3) sin nada de Android, para probarlas con pruebas unitarias.
 */

const val DICTADO_SIN_PERMISO = "No tenemos permiso para usar el micrófono. Puedes seguir escribiendo con el teclado o activar el permiso en los ajustes del teléfono."
const val DICTADO_SIN_SERVICIO = "Tu teléfono no tiene un servicio de dictado por voz. Puedes seguir escribiendo con el teclado."

/**
 * Agrega la frase dictada AL FINAL de lo que ya está escrito: con un espacio de por medio, con mayúscula al empezar
 * (o después de un punto) y sin pasarse de [maximo] caracteres.
 */
fun unirDictado(actual: String, dictado: String, maximo: Int = Int.MAX_VALUE): String {
    val frase = dictado.trim().replace(Regex("\\s+"), " ")
    if (frase.isEmpty()) return actual
    val base = actual.trimEnd(' ')
    val empiezaOracion = base.isEmpty() || base.last() in ".!?\n"
    val nueva = if (empiezaOracion) frase.replaceFirstChar { it.uppercase() } else frase
    val union = when {
        base.isEmpty() -> nueva
        base.endsWith("\n") -> base + nueva
        else -> "$base $nueva"
    }
    return union.take(maximo)
}

/** Texto resultante de dictar y dónde queda el cursor (justo después de lo que se insertó). */
data class ResultadoDictado(val texto: String, val cursor: Int)

/**
 * Inserta lo dictado donde está el cursor (issue 11.1.1). Si el cursor está al final del texto (lo normal, y lo que
 * pasa cuando la persona no lo mueve), funciona igual que [unirDictado]. Si está en medio, agrega la frase ahí:
 * con un espacio de por medio (sin duplicarlos, y sin espacio antes de una coma, un punto, etc.), con mayúscula
 * solo si empieza una oración, sin borrar nada del texto y sin pasarse de [maximo] caracteres (se recorta lo
 * dictado, nunca lo que ya estaba escrito). Si no cabe nada, deja el texto como estaba.
 */
fun insertarDictado(actual: String, dictado: String, cursor: Int, maximo: Int = Int.MAX_VALUE): ResultadoDictado {
    val frase = dictado.trim().replace(Regex("\\s+"), " ")
    val posicion = cursor.coerceIn(0, actual.length)
    if (frase.isEmpty()) return ResultadoDictado(actual, posicion)

    val antesCrudo = actual.substring(0, posicion)
    val despues = actual.substring(posicion).trimStart(' ')
    if (despues.isEmpty()) {
        // cursor al final (o solo con espacios después): se agrega al final como siempre
        val texto = unirDictado(antesCrudo, dictado, maximo)
        return ResultadoDictado(texto, texto.length)
    }

    val antes = antesCrudo.trimEnd(' ')
    val empiezaOracion = antes.isEmpty() || antes.last() in ".!?\n"
    val nueva = if (empiezaOracion) frase.replaceFirstChar { it.uppercase() } else frase
    val espacioAntes = if (antes.isEmpty() || antes.endsWith("\n")) "" else " "
    val espacioDespues = if (despues.first() in ".,;:!?)\n") "" else " "

    val disponible = maximo - (antes.length + espacioAntes.length + espacioDespues.length + despues.length)
    if (disponible <= 0) return ResultadoDictado(actual, posicion)
    val insertada = nueva.take(disponible).trimEnd()
    if (insertada.isEmpty()) return ResultadoDictado(actual, posicion)

    val texto = antes + espacioAntes + insertada + espacioDespues + despues
    return ResultadoDictado(texto, antes.length + espacioAntes.length + insertada.length)
}

/**
 * Dónde queda el cursor después de dictar (issue 11.1): al final del texto resultante, que es justo donde termina
 * lo que se agregó (unirDictado siempre agrega al final y respeta el máximo de caracteres).
 */
fun posicionDelCursorTrasDictar(textoResultante: String): Int = textoResultante.length

/**
 * Mensaje en español claro para cada código de error de SpeechRecognizer. Devuelve null cuando el error no debe
 * mostrarse (el 5 es la cancelación que hace la propia app al salir de la pantalla).
 */
fun mensajeDeErrorDictado(codigo: Int): String? = when (codigo) {
    5 -> null
    9 -> DICTADO_SIN_PERMISO
    6, 7 -> "No te entendí. Inténtalo de nuevo, hablando cerca del teléfono."
    1, 2, 4 -> "No se pudo dictar sin conexión a internet. Conéctate o sigue escribiendo con el teclado."
    3 -> "No pudimos usar el micrófono. Revisa que otra app no lo esté usando."
    8 -> "El dictado está ocupado. Espera un momento e inténtalo de nuevo."
    12, 13 -> "Tu teléfono no tiene dictado en español. Puedes seguir escribiendo con el teclado."
    else -> "No se pudo dictar. Puedes seguir escribiendo con el teclado."
}
