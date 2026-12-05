package com.example.crisalida

import com.example.crisalida.data.TEXTO_SERVIDOR_DESPERTANDO
import com.example.crisalida.data.TEXTO_SERVIDOR_NO_RESPONDIO
import com.example.crisalida.data.UMBRAL_AVISO_SERVIDOR_MS
import com.example.crisalida.data.debeAvisarServidorLento
import com.example.crisalida.data.esFallaDeArranque
import com.example.crisalida.data.pausaAntesDeReintentar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglaServidorLentoTest {

    @Test fun sinPeticionEsperandoNoAvisa() = assertFalse(debeAvisarServidorLento(null))

    @Test fun antesDelUmbralNoAvisa() {
        assertFalse(debeAvisarServidorLento(0))
        assertFalse(debeAvisarServidorLento(UMBRAL_AVISO_SERVIDOR_MS - 1))
    }

    @Test fun enElUmbralYDespuesAvisa() {
        assertEquals(8_000L, UMBRAL_AVISO_SERVIDOR_MS)
        assertTrue(debeAvisarServidorLento(8_000))
        assertTrue(debeAvisarServidorLento(60_000))
    }

    @Test fun soloSeReintentaSolo502Y503() {
        assertTrue(esFallaDeArranque(502))
        assertTrue(esFallaDeArranque(503))
        for (c in listOf(0, 200, 400, 401, 404, 409, 429, 500, 504)) assertFalse(esFallaDeArranque(c))
    }

    @Test fun pausasDeReintentoYLimite() {
        assertEquals(3_000L, pausaAntesDeReintentar(0))
        assertEquals(5_000L, pausaAntesDeReintentar(1))
        assertEquals(8_000L, pausaAntesDeReintentar(2))
        assertNull(pausaAntesDeReintentar(3))
        assertNull(pausaAntesDeReintentar(-1))
    }

    @Test fun losTextosDicenLoQueDeben() {
        assertEquals("Estamos despertando el servidor, puede tardar hasta 1 minuto", TEXTO_SERVIDOR_DESPERTANDO)
        assertTrue(TEXTO_SERVIDOR_NO_RESPONDIO.contains("sigue aquí"))
    }
}