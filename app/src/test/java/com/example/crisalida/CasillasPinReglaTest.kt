package com.example.crisalida

import com.example.crisalida.data.casillaActivaDelPin
import org.junit.Assert.assertEquals
import org.junit.Test

class CasillasPinReglaTest {
    @Test
    fun sinFocoNingunaCasillaSeMarca() {
        assertEquals(-1, casillaActivaDelPin(0, tieneFoco = false))
        assertEquals(-1, casillaActivaDelPin(3, tieneFoco = false))
    }

    @Test
    fun conFocoYVacioSeMarcaLaPrimera() {
        assertEquals(0, casillaActivaDelPin(0, tieneFoco = true))
    }

    @Test
    fun laActivaEsLaQueSigueDeLlenar() {
        assertEquals(1, casillaActivaDelPin(1, tieneFoco = true))
        assertEquals(4, casillaActivaDelPin(4, tieneFoco = true))
        assertEquals(5, casillaActivaDelPin(5, tieneFoco = true))
    }

    @Test
    fun conElPinCompletoSeMarcaLaUltima() {
        assertEquals(5, casillaActivaDelPin(6, tieneFoco = true))
    }

    @Test
    fun unLargoRaroNoSaleDeLasCasillas() {
        assertEquals(0, casillaActivaDelPin(-2, tieneFoco = true))
        assertEquals(5, casillaActivaDelPin(99, tieneFoco = true))
    }
}
