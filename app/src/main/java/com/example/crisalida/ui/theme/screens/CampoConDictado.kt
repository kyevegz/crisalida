package com.example.crisalida.ui.theme.screens

import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.crisalida.data.insertarDictado

/**
 * Campo de texto largo que sabe dónde está el cursor (issues 11.1 y 11.1.1).
 *
 * Con un campo de texto normal (que recibe solo un String) no se puede saber ni mover el cursor. Este estado guarda
 * el texto junto con el cursor, para dictar justo donde está (por defecto, al final) y dejarlo al final de lo
 * dictado. El texto de la pantalla (el String de siempre) sigue siendo el que manda: aquí solo se sincroniza.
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

    /**
     * Inserta lo dictado donde está el cursor (al final si la persona no lo movió) y deja el cursor justo después de
     * lo insertado, para que el siguiente dictado siga desde ahí.
     */
    fun dictar(frase: String) {
        val resultado = insertarDictado(leerTexto(), frase, valor.selection.max, maximo)
        valor = TextFieldValue(resultado.texto, TextRange(resultado.cursor))
        escribirTexto(resultado.texto)
        pedidosDeEnfoque++
    }

    /** Si el texto cambió por otro lado (se guardó y se limpió, se restauró un borrador, se aplicó el máximo). */
    internal fun sincronizar(texto: String) {
        if (valor.text != texto) {
            // si el campo estaba vacío y el texto llega de fuera (un borrador), el cursor va al final;
            // si no, se conserva donde estaba (por ejemplo cuando se aplica el máximo de caracteres)
            val cursor = if (valor.text.isEmpty()) texto.length else valor.selection.end.coerceIn(0, texto.length)
            valor = TextFieldValue(texto, TextRange(cursor))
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
