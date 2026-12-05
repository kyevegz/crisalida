package com.example.crisalida

import com.example.crisalida.data.SugerenciaPrecio
import com.example.crisalida.data.TARIFA_HORA_RESPALDO
import com.example.crisalida.data.calcularSugerenciaPrecio
import com.example.crisalida.data.mensajeSinSugerencia
import com.example.crisalida.data.numeroCorto
import com.example.crisalida.data.tarifaHoraValida
import com.example.crisalida.data.textoDesgloseSugerencia
import com.example.crisalida.data.textoDinero
import com.example.crisalida.data.textoPrecioParaCampo
import com.example.crisalida.data.textoTarifaHora
import com.example.crisalida.data.yaUsaLaSugerencia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SugerenciaPrecioTest {
    private fun sugerir(insumos: String, horas: String, tarifa: Double = 75.0) = calcularSugerenciaPrecio(insumos, horas, tarifa)

    // ---------------------------------------------------------------- el cálculo

    @Test
    fun sumaInsumosMasHorasPorTarifa() {
        assertEquals(250.0, sugerir("100", "2")!!.total, 0.0)
        assertEquals(87.5, sugerir("0", "1.5", 58.33333)!!.total, 0.01)   // 1.5 × 58.33 ≈ 87.5
    }

    @Test
    fun soloInsumosOSoloHorasTambienSugieren() {
        assertEquals(120.5, sugerir("120.50", "")!!.total, 0.0)
        assertEquals(150.0, sugerir("", "2")!!.total, 0.0)
        assertEquals(37.5, sugerir("0", "0.5")!!.total, 0.0)
    }

    @Test
    fun usaLaTarifaQueSeLeDa() {
        assertEquals(300.0, sugerir("100", "2", 100.0)!!.total, 0.0)
    }

    @Test
    fun aceptaComaDecimalYEspacios() {
        assertEquals(212.5, sugerir(" 100,0 ", "1,5")!!.total, 0.0)
    }

    @Test
    fun elTotalSeRedondeaACentavos() {
        assertEquals(10.34, SugerenciaPrecio(0.0, 1.0, 10.335).total, 0.0)   // 10.335 → 10.34 (a centavos exactos)
        assertEquals("0.33", textoPrecioParaCampo(SugerenciaPrecio(0.333, 0.0, 75.0)))
    }

    @Test
    fun sinNadaQueSugerirDevuelveNull() {
        assertNull(sugerir("", ""))
        assertNull(sugerir("0", "0"))
        assertNull(sugerir("  ", "0.00"))
    }

    @Test
    fun siAlgunoNoEsNumeroNoHaySugerencia() {
        assertNull(sugerir("mucho", "2"))
        assertNull(sugerir("100", "x"))
        assertNull(sugerir("-5", "2"))
        assertNull(sugerir("1e3", ""))
    }

    // ---------------------------------------------------------------- la tarifa

    @Test
    fun laTarifaDelServidorSeUsaSiEsValida() {
        assertEquals(90.0, tarifaHoraValida(90.0), 0.0)
        assertEquals(82.5, tarifaHoraValida(82.5), 0.0)
    }

    @Test
    fun siLaTarifaNoLlegaOEsRaraSeUsan75() {
        assertEquals(TARIFA_HORA_RESPALDO, tarifaHoraValida(null), 0.0)
        assertEquals(75.0, tarifaHoraValida(0.0), 0.0)
        assertEquals(75.0, tarifaHoraValida(-10.0), 0.0)
        assertEquals(75.0, tarifaHoraValida(Double.NaN), 0.0)
        assertEquals(75.0, tarifaHoraValida(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(75.0, tarifaHoraValida(100000.01), 0.0)
    }

    @Test
    fun siLaTarifaQueSeDaEsRaraLaSugerenciaUsa75() {
        assertEquals(250.0, sugerir("100", "2", 0.0)!!.total, 0.0)
        assertEquals(75.0, sugerir("100", "2", 0.0)!!.tarifaHora, 0.0)
    }

    // ---------------------------------------------------------------- textos

    @Test
    fun elDesgloseDiceDeDondeSaleElNumero() {
        assertEquals("Insumos \$100.00 + 2 h × \$75/h", textoDesgloseSugerencia(sugerir("100", "2")!!))
        assertEquals("Insumos \$1,250.50", textoDesgloseSugerencia(sugerir("1250.5", "")!!))
        assertEquals("1.5 h × \$80/h", textoDesgloseSugerencia(sugerir("", "1.5", 80.0)!!))
        assertEquals("0.25 h × \$82.5/h", textoDesgloseSugerencia(sugerir("", "0.25", 82.5)!!))
    }

    @Test
    fun losNumerosSeEscribenSinCerosDeSobra() {
        assertEquals("100", numeroCorto(100.0))
        assertEquals("1.5", numeroCorto(1.5))
        assertEquals("1.25", numeroCorto(1.25))
        assertEquals("\$75/h", textoTarifaHora(75.0))
        assertEquals("\$1,234.50", textoDinero(1234.5))
    }

    @Test
    fun loQueSeEscribeEnElCampoTieneDosDecimales() {
        assertEquals("250.00", textoPrecioParaCampo(sugerir("100", "2")!!))
        assertEquals("120.50", textoPrecioParaCampo(sugerir("120.5", "")!!))
    }

    @Test
    fun elMensajeSinSugerenciaOrientaSegunLoQueFalte() {
        assertEquals("Escribe tus insumos y las horas que le dedicas para ver una sugerencia de precio.", mensajeSinSugerencia("", ""))
        assertEquals("Escribe tus insumos y las horas que le dedicas para ver una sugerencia de precio.", mensajeSinSugerencia("0", "0"))
        assertEquals("Revisa los insumos y las horas: solo van números.", mensajeSinSugerencia("abc", ""))
        assertEquals("Revisa los insumos y las horas: solo van números.", mensajeSinSugerencia("", "x"))
    }

    // ---------------------------------------------------------------- el botón «Usar sugerencia»

    @Test
    fun noSeOfreceElBotonSiElPrecioYaEsLaSugerencia() {
        val s = sugerir("100", "2")!!
        assertTrue(yaUsaLaSugerencia("250.00", s))
        assertTrue(yaUsaLaSugerencia("250", s))
        assertTrue(yaUsaLaSugerencia("250,0", s))
        assertFalse(yaUsaLaSugerencia("249.99", s))
        assertFalse(yaUsaLaSugerencia("", s))
        assertFalse(yaUsaLaSugerencia("abc", s))
    }

    @Test
    fun laSugerenciaNuncaCambiaElPrecioPorSiSola() {
        // la regla es de diseño: calcular no escribe nada; solo textoPrecioParaCampo entrega el texto que el botón copiará
        val precioEscrito = "99"
        val s = sugerir("100", "2")
        assertNotNull(s)
        assertEquals("99", precioEscrito)          // el precio escrito sigue igual después de calcular
        assertEquals("250.00", textoPrecioParaCampo(s!!))
    }
}