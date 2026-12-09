package com.example.crisalida

import com.example.crisalida.data.PestanaVendedora
import com.example.crisalida.data.etiquetaPestanaVendedora
import org.junit.Assert.assertEquals
import org.junit.Test

/** Pestañas del Perfil de la vendedora (issue 15.5b). */
class PestanasPerfilTest {
    @Test
    fun sonTresEnEsteOrden() {
        assertEquals(listOf("Portafolio", "Mis borradores", "Mis ventas"), PestanaVendedora.values().map { it.titulo })
        assertEquals(0, PestanaVendedora.PORTAFOLIO.ordinal)   // el Perfil abre en el portafolio
    }

    @Test
    fun laPestanaDeBorradoresDiceCuantosHay() {
        assertEquals("Mis borradores", etiquetaPestanaVendedora(PestanaVendedora.BORRADORES, 0))
        assertEquals("Mis borradores (3)", etiquetaPestanaVendedora(PestanaVendedora.BORRADORES, 3))
    }

    @Test
    fun laDeVentasNuncaLlevaNumero() {
        assertEquals("Mis ventas", etiquetaPestanaVendedora(PestanaVendedora.VENTAS, 4))
    }

    @Test
    fun laDelPortafolioNuncaLlevaNumero() {
        assertEquals("Portafolio", etiquetaPestanaVendedora(PestanaVendedora.PORTAFOLIO, 5))
    }
}