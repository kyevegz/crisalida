package com.example.crisalida.ui.theme.screens

import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.crisalida.data.posicionDelCursorTrasDictar
import com.example.crisalida.data.unirDictado

/**
 * Campo de texto largo que sabe dónde está el cursor (issue 11.1).
 *
 * Con un campo de texto normal (que recibe solo un String), cuando el texto cambia desde fuera, como al dictar,
 * el cursor se queda donde estaba. Este estado guarda el texto junto con el cursor, para poder ponerlo al final de
 * lo dictado. El texto de la pantalla (el String de siempre) sigue siendo el que manda: aquí solo se sincroniza.
 *
 * Uso en el campo:
 *   value = campo.valor, onValueChange = campo::alEscribir, modifier = Modifier.focusRequester(campo.enfoque)
 * Uso en el botón:
 *   BotonDictado(alDictar = { campo.dictar(it) })
 */
@Stable
class CampoConDictado internal constructor(
    private val leerTexto: () -> String,
    private val escribirTexto: (String) -> Unit,
    private val maximo: Int
) {
    var valor by mutableStateOf(TextFieldValue(leerTexto(), TextRange(leerTexto().length)))
        private set

    /** Para pedirle el foco al campo después de dictar: así el cursor se ve y se puede seguir con el teclado. */
    val enfoque = FocusRequester()
    var pedidosDeEnfoque by mutableIntStateOf(0)
        private set

    /** Cuando la persona escribe con el teclado. */
    fun alEscribir(nuevo: TextFieldValue) {
        valor = nuevo
        escribirTexto(nuevo.text)
    }

    /** Agrega lo dictado al final de lo escrito y deja el cursor al final del texto agregado. */
    fun dictar(frase: String) {
        val texto = unirDictado(leerTexto(), frase, maximo)
        valor = TextFieldValue(texto, TextRange(posicionDelCursorTrasDictar(texto)))
        escribirTexto(texto)
        pedidosDeEnfoque++
    }

    /** Si el texto cambió por otro lado (se guardó y se limpió, se restauró un borrador, se aplicó el máximo). */
    internal fun sincronizar(texto: String) {
        if (valor.text != texto) {
            valor = TextFieldValue(texto, TextRange(valor.selection.end.coerceIn(0, texto.length)))
        }
    }
}

/**
 * [texto] es el String que ya tiene la pantalla y [alCambiar] lo actualiza (con sus límites y avisos de siempre).
 * [maximo] es el tope de caracteres del campo, si lo tiene.
 */
@Composable
fun rememberCampoConDictado(
    texto: String,
    alCambiar: (String) -> Unit,
    maximo: Int = Int.MAX_VALUE
): CampoConDictado {
    val textoAhora by rememberUpdatedState(texto)
    val cambiarAhora by rememberUpdatedState(alCambiar)
    val campo = remember { CampoConDictado({ textoAhora }, { cambiarAhora(it) }, maximo) }
    campo.sincronizar(texto)
    LaunchedEffect(campo.pedidosDeEnfoque) {
        if (campo.pedidosDeEnfoque > 0) {
            try { campo.enfoque.requestFocus() } catch (e: Exception) { /* el campo ya no está en pantalla */ }
        }
    }
    return campo
}
