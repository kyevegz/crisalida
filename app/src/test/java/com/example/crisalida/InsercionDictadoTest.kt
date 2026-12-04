package com.example.crisalida

import com.example.crisalida.data.insertarDictado
import com.example.crisalida.data.unirDictado
import org.junit.Assert.assertEquals
import org.junit.Test

class InsercionDictadoTest {
    @Test
    fun alFinalEsIgualQueUnirDictado() {
        val r = insertarDictado("Quiero un pastel", "para el sábado", 16)
        assertEquals(unirDictado("Quiero un pastel", "para el sábado"), r.texto)
        assertEquals(r.texto.length, r.cursor)
    }

    @Test
    fun unCursorPasadoDelFinalSeTrataComoElFinal() {
        val r = insertarDictado("Hola", "amigo", 99)
        assertEquals("Hola amigo", r.texto)
        assertEquals(10, r.cursor)
    }

    @Test
    fun enMedioSeInsertaDondeEstaElCursor() {
        val r = insertarDictado("Hola mundo", "querido", 4)
        assertEquals("Hola querido mundo", r.texto)
        assertEquals(12, r.cursor)   // justo despues de "querido"
    }

    @Test
    fun alInicioEmpiezaConMayuscula() {
        val r = insertarDictado("mundo", "hola", 0)
        assertEquals("Hola mundo", r.texto)
        assertEquals(4, r.cursor)
    }

    @Test
    fun despuesDeUnPuntoEmpiezaConMayuscula() {
        val r = insertarDictado("Hola. Adiós", "gracias", 5)
        assertEquals("Hola. Gracias Adiós", r.texto)
    }

    @Test
    fun noMeteEspacioAntesDeUnaComa() {
        val r = insertarDictado("Hola, amigo", "querido", 4)
        assertEquals("Hola querido, amigo", r.texto)
        assertEquals(12, r.cursor)
    }

    @Test
    fun noDuplicaLosEspaciosDeAlrededor() {
        val r = insertarDictado("Hola   mundo", "querido", 5)
        assertEquals("Hola querido mundo", r.texto)
    }

    @Test
    fun conSaltoDeLineaNoMeteEspacioDeMas() {
        val r = insertarDictado("Hola\nmundo", "querido", 5)
        assertEquals("Hola\nQuerido mundo", r.texto)
        assertEquals(12, r.cursor)
    }

    @Test
    fun nuncaBorraNiRecortaLoQueYaEstabaEscrito() {
        val r = insertarDictado("Hola mundo", "querido", 4, maximo = 14)
        assertEquals("Hola que mundo", r.texto)   // se recorta lo dictado
        assertEquals(14, r.texto.length)
        assertEquals(8, r.cursor)
    }

    @Test
    fun sinEspacioEnElMaximoNoCambiaNada() {
        val r = insertarDictado("Hola mundo", "querido", 4, maximo = 10)
        assertEquals("Hola mundo", r.texto)
        assertEquals(4, r.cursor)
    }

    @Test
    fun unaFraseVaciaNoCambiaNada() {
        val r = insertarDictado("Hola mundo", "   ", 4)
        assertEquals("Hola mundo", r.texto)
        assertEquals(4, r.cursor)
    }

    @Test
    fun enUnCampoVacioEmpiezaConMayuscula() {
        val r = insertarDictado("", "necesito un pastel", 0)
        assertEquals("Necesito un pastel", r.texto)
        assertEquals(18, r.cursor)
    }

    @Test
    fun dictarDosVecesSigueDesdeDondeQuedoElCursor() {
        val primero = insertarDictado("Hola mundo", "querido", 4)
        val segundo = insertarDictado(primero.texto, "y amado", primero.cursor)
        assertEquals("Hola querido y amado mundo", segundo.texto)
    }
}
