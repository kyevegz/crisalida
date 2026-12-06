package com.example.crisalida

import com.example.crisalida.data.EstadoCobros
import com.example.crisalida.data.cobrosNoDisponibles
import com.example.crisalida.data.esEnlaceDeStripe
import com.example.crisalida.data.estadoCobrosDe
import com.example.crisalida.data.textosCobros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de la pantalla «Cobros» (issue 13.5b): estados, textos y enlaces que se pueden abrir. */
class CobrosTest {

    @Test
    fun sinCuentaOSinVerificarSeVeSinActivar() {
        assertEquals(EstadoCobros.SIN_ACTIVAR, estadoCobrosDe("sin_verificar"))
        assertEquals(EstadoCobros.SIN_ACTIVAR, estadoCobrosDe(null))
    }

    @Test
    fun unEstadoDesconocidoCuentaComoSinActivar() {
        assertEquals(EstadoCobros.SIN_ACTIVAR, estadoCobrosDe("algo_nuevo"))
    }

    @Test
    fun pendienteSeVeEnRevision() {
        assertEquals(EstadoCobros.EN_REVISION, estadoCobrosDe("pendiente"))
    }

    @Test
    fun verificadaSeVeActivos() {
        assertEquals(EstadoCobros.ACTIVOS, estadoCobrosDe("verificada"))
        assertEquals(EstadoCobros.ACTIVOS, estadoCobrosDe("pendiente", puedeRecibirDinero = true))
    }

    @Test
    fun elBotonCambiaSegunTengaCuentaONoYDesapareceConLosCobrosActivos() {
        assertEquals("Activar cobros", textosCobros(EstadoCobros.SIN_ACTIVAR, tieneCuenta = false).boton)
        assertEquals("Continuar registro", textosCobros(EstadoCobros.SIN_ACTIVAR, tieneCuenta = true).boton)
        assertEquals("Continuar registro", textosCobros(EstadoCobros.EN_REVISION, tieneCuenta = true).boton)
        assertNull(textosCobros(EstadoCobros.ACTIVOS, tieneCuenta = true).boton)
    }

    @Test
    fun sinCobrosActivosElTextoDiceQueSePuedePublicarPeroNoSeLePagara() {
        for (e in listOf(EstadoCobros.SIN_ACTIVAR, EstadoCobros.EN_REVISION)) {
            val detalle = textosCobros(e, false).detalle
            assertTrue(detalle.contains("seguir publicando"))
            assertTrue(detalle.contains("todavía no se te podrá pagar"))
        }
    }

    @Test
    fun laExplicacionDiceQueCrisalidaNoGuardaLosDatosYQueLasDemasSoloVenElSeudonimo() {
        val detalle = textosCobros(EstadoCobros.SIN_ACTIVAR, false).detalle
        assertTrue(detalle.contains("Crisálida no los ve ni los guarda"))
        assertTrue(detalle.contains("seudónimo"))
    }

    @Test
    fun cadaEstadoTieneSuEtiquetaEnTexto() {
        assertEquals("Sin activar", textosCobros(EstadoCobros.SIN_ACTIVAR, false).etiqueta)
        assertEquals("En revisión", textosCobros(EstadoCobros.EN_REVISION, true).etiqueta)
        assertEquals("Activos", textosCobros(EstadoCobros.ACTIVOS, true).etiqueta)
    }

    @Test
    fun soloSeAbrenEnlacesHttpsDeStripe() {
        assertTrue(esEnlaceDeStripe("https://connect.stripe.com/setup/e/acct_1/abc"))
        assertTrue(esEnlaceDeStripe("https://stripe.com/algo"))
        assertTrue(esEnlaceDeStripe("HTTPS://Connect.Stripe.com/x"))
    }

    @Test
    fun noSeAbrenEnlacesQueNoSeanDeStripe() {
        assertFalse(esEnlaceDeStripe(null))
        assertFalse(esEnlaceDeStripe(""))
        assertFalse(esEnlaceDeStripe("http://connect.stripe.com/x"))          // sin https
        assertFalse(esEnlaceDeStripe("https://evil.com/connect.stripe.com"))   // el dominio solo aparece en la ruta
        assertFalse(esEnlaceDeStripe("https://stripe.com.evil.com/x"))
        assertFalse(esEnlaceDeStripe("https://notstripe.com/x"))
        assertFalse(esEnlaceDeStripe("https://stripe.com@evil.com/x"))         // truco con usuario@dominio
        assertFalse(esEnlaceDeStripe("javascript:alert(1)"))
        assertFalse(esEnlaceDeStripe("intent://stripe.com#Intent;end"))
        assertFalse(esEnlaceDeStripe("no es un enlace"))
    }

    @Test
    fun conPagosApagadosOSinPermisoLaTarjetaNoSeMuestra() {
        assertTrue(cobrosNoDisponibles(503))
        assertTrue(cobrosNoDisponibles(403))
        assertFalse(cobrosNoDisponibles(0))      // sin respuesta: se muestra con «Reintentar»
        assertFalse(cobrosNoDisponibles(502))
        assertNotNull(textosCobros(EstadoCobros.ACTIVOS, true).detalle)
    }
}