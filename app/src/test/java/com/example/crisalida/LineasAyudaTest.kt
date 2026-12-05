package com.example.crisalida

import com.example.crisalida.data.LINEAS_AYUDA
import com.example.crisalida.data.LineaAyuda
import com.example.crisalida.data.descripcionParaLeer
import com.example.crisalida.data.numeroParaLeer
import com.example.crisalida.data.numeroParaMarcar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineasAyudaTest {
    @Test
    fun estanLasCincoLineas() {
        assertEquals(5, LINEAS_AYUDA.size)
        assertEquals(LINEAS_AYUDA.size, LINEAS_AYUDA.map { it.numero }.toSet().size)   // sin repetidos
        assertTrue(LINEAS_AYUDA.all { it.descripcion.isNotBlank() })
    }

    @Test
    fun alMarcadorSoloLeLlegaranDigitos() {
        assertEquals(listOf("911", "075", "4731640369", "089", "8002900024"), LINEAS_AYUDA.map { numeroParaMarcar(it.numero) })
    }

    @Test
    fun conMasSeConservaElSignoMas() {
        assertEquals("+524731640369", numeroParaMarcar("+52 473 164 0369"))
    }

    @Test
    fun losNumerosCortosSeLeenDigitoPorDigito() {
        assertEquals("0 7 5", numeroParaLeer("0-7-5"))
        assertEquals("9 1 1", numeroParaLeer("9-1-1"))
    }

    @Test
    fun losNumerosLargosSeLeenPorGrupos() {
        assertEquals("4 7 3, 1 6 4, 0 3 6 9", numeroParaLeer("473 164 0369"))
        assertEquals("8 0 0, 2 9 0, 0 0 2 4", numeroParaLeer("800 290 0024"))
    }

    @Test
    fun talkBackAnunciaLaDescripcionYElNumero() {
        assertEquals(
            "Llamar: Línea de Atención a las Mujeres, 0 7 5",
            descripcionParaLeer(LineaAyuda("0-7-5", "Línea de Atención a las Mujeres"))
        )
    }
}
