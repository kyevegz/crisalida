package com.example.crisalida

import com.example.crisalida.data.VERSION_AVISO
import com.example.crisalida.ui.theme.screens.TextosLegales
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue 13.14b: el aviso de privacidad y los términos dicen lo que de verdad hace el cobro con Stripe,
 * y la versión que manda la app es la misma que exige el servidor (AVISO_VERSION = 3).
 * Si cambias el texto del aviso, sube la versión aquí y en el servidor el mismo día.
 */
class AvisoLegalTest {

    private val aviso = TextosLegales.avisoPrivacidad
    private val terminos = TextosLegales.terminosDeUso

    @Test fun laVersionDelAvisoEsLaTresYSeSubeJuntoConElServidor() {
        assertEquals("3", VERSION_AVISO)
    }

    @Test fun elAvisoMencionaAStripeComoProcesadorDePagos() {
        assertTrue(aviso.contains("Stripe"))
        assertTrue(aviso.contains("stripe.com/privacy"))
    }

    @Test fun elAvisoDiceQueLosDatosDeTarjetaNuncaPasanPorCrisalida() {
        assertTrue(aviso.contains("Crisálida nunca los ve ni los guarda"))
        assertTrue(aviso.contains("Nunca guardamos los datos de tu tarjeta"))
    }

    @Test fun elAvisoDiceQueDatosVanAStripeEnCadaMetodoDePago() {
        assertTrue("OXXO: nombre y correo", aviso.contains("OXXO") && aviso.contains("nombre y el correo"))
        assertTrue("OXXO no se guarda", aviso.contains("Crisálida no los guarda"))
        assertTrue("transferencia", aviso.contains("transferencia"))
        assertTrue("vendedoras: identidad", aviso.contains("verificar tu identidad"))
        assertTrue("correo y país", aviso.contains("tu correo y tu país"))
        assertTrue("seudónimo", aviso.contains("Tu seudónimo no se manda a Stripe"))
    }

    @Test fun elAvisoYaNoDiceQueNoSeComparteConTerceros() {
        assertFalse(aviso.contains("ni los compartimos con terceros"))
        assertTrue(aviso.contains("No vendemos tus datos"))
    }

    @Test fun elAvisoSigueMencionandoLoQueYaDecia() {
        assertTrue(aviso.contains("Dictado por voz"))
        assertTrue(aviso.contains("Tus derechos"))
        assertTrue(aviso.contains("No te pedimos tu nombre real"))
    }

    @Test fun losTerminosYaNoDicenQueLasComprasNoEstanActivas() {
        assertFalse(terminos.contains("todavía no está activo"))
    }

    @Test fun losTerminosExplicanLasReglasDePagos() {
        assertTrue(terminos.contains("Stripe"))
        assertTrue("comisión", terminos.contains("8 %") && terminos.contains("comisión"))
        assertTrue("custodia", terminos.contains("custodia"))
        assertTrue("2 días de espera", terminos.contains("2 días después"))
        assertTrue("arrepentimiento", terminos.contains("arrepentimiento") && terminos.contains("hasta 2 días"))
        assertTrue("falta de entrega", terminos.contains("hasta 7 días"))
        assertTrue("OXXO", terminos.contains("Los pagos en OXXO no se reembolsan"))
        assertTrue("retos", terminos.contains("Rechazar una entrega nunca cobra"))
    }

    @Test fun losTextosNoTraenClavesDeStripe() {
        val clave = Regex("(sk|pk|rk)_(test|live)_|whsec_|acct_")
        assertFalse(clave.containsMatchIn(aviso))
        assertFalse(clave.containsMatchIn(terminos))
    }
}
