package com.example.crisalida

import com.example.crisalida.data.NivelInfo
import com.example.crisalida.data.textoFloresPorSubir
import com.example.crisalida.data.textoNivelEnLista
import com.example.crisalida.data.textoProximoNivel
import com.example.crisalida.data.textoRequisitoNivel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Textos de «¿Cómo subo de nivel?» (issue 15.2b). */
class NivelesTest {
    private fun nivel(siguiente: String?, requeridas: Int?) =
        NivelInfo(nivel = 2, nombre = "Brote", descripcion = null, actividades = 3, actividadesSiguiente = requeridas,
            siguienteNombre = siguiente, porcentaje = 30)

    @Test
    fun elPrimerNivelNoPideNada() {
        assertEquals("al empezar", textoRequisitoNivel(0))
    }

    @Test
    fun losRequisitosUsanSingularYPlural() {
        assertEquals("1 actividad", textoRequisitoNivel(1))
        assertEquals("5 actividades", textoRequisitoNivel(5))
    }

    @Test
    fun elProximoNivelDiceCuantoLlevaYCuantoPide() {
        assertEquals("Próximo nivel: Flor • 3/10 actividades", textoProximoNivel(nivel("Flor", 10)))
    }

    @Test
    fun sinSiguienteNivelDiceQueLlegoAlMaximo() {
        assertEquals("¡Llegaste al nivel máximo!", textoProximoNivel(nivel(null, null)))
    }

    @Test
    fun soloSuNivelLlevaTu() {
        assertTrue(textoNivelEnLista(2, "Brote", true).endsWith("(tú)"))
        assertFalse(textoNivelEnLista(3, "Flor", false).contains("tú"))
        assertTrue(textoNivelEnLista(3, "Flor", false).startsWith("Nivel 3 · Flor"))
    }

    @Test
    fun lasFloresPorSubirSoloSeMencionanSiElServidorLasDio() {
        assertFalse(textoFloresPorSubir(null).contains("regalo"))
        assertTrue(textoFloresPorSubir(15).contains("15 flores de regalo"))
        assertTrue(textoFloresPorSubir(null).contains("no sube de nivel"))
    }
}