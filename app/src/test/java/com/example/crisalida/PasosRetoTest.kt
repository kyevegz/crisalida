package com.example.crisalida

import com.example.crisalida.data.DatosReto
import com.example.crisalida.data.TOTAL_PASOS_RETO
import com.example.crisalida.data.erroresDelPasoReto
import com.example.crisalida.data.hayContenidoParaBorradorReto
import com.example.crisalida.data.limiteDelRetoMillis
import com.example.crisalida.data.nombreDelPasoReto
import com.example.crisalida.data.pasoAnteriorReto
import com.example.crisalida.data.pasoSiguienteReto
import com.example.crisalida.data.pasoValidoReto
import com.example.crisalida.data.primerPasoConErroresReto
import com.example.crisalida.data.puedeAvanzarReto
import com.example.crisalida.data.textoIndicadorPasoReto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PasosRetoTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val zona = TimeZone.getTimeZone("GMT-6")   // hora de México, sin horario de verano

    private fun utcMillis(anio: Int, mes: Int, dia: Int, hora: Int = 0, minuto: Int = 0): Long =
        Calendar.getInstance(utc).apply { clear(); set(anio, mes, dia, hora, minuto, 0) }.timeInMillis

    // «ahora» fijo: 1 de diciembre de 2026, 12:00 en México (18:00 UTC)
    private val ahora = utcMillis(2026, Calendar.DECEMBER, 1, 18, 0)
    private val diezDeDic = utcMillis(2026, Calendar.DECEMBER, 10)   // el selector da medianoche UTC

    private val paso1Completo = DatosReto(
        titulo = "Pasar a Excel unas cuentas",
        categoriaId = 3,
        descripcion = "Necesito pasar unas cuentas a una hoja de cálculo."
    )
    private val completo = paso1Completo.copy(recompensa = "150.00", fechaMillis = diezDeDic, hora = 18, minuto = 30)

    private fun e(paso: Int, d: DatosReto) = erroresDelPasoReto(paso, d, ahora, zona)

    // ---------------------------------------------------------------- paso 1

    @Test
    fun elPaso1VacioPideTituloCategoriaYDescripcion() {
        assertEquals(listOf("titulo", "categoria", "descripcion"), e(1, DatosReto()).keys.toList())
    }

    @Test
    fun elPaso1CompletoNoTieneErrores() {
        assertTrue(e(1, paso1Completo).isEmpty())
    }

    @Test
    fun elTituloNecesitaAlMenosCincoLetrasSinContarEspaciosDeLosLados() {
        assertEquals("Al título le falta 1 carácter (mínimo 5).", e(1, paso1Completo.copy(titulo = "  Hola ")).get("titulo"))
        assertTrue(e(1, paso1Completo.copy(titulo = "Holas")).isEmpty())
    }

    @Test
    fun laDescripcionNecesitaAlMenosVeinteCaracteres() {
        assertEquals(
            "A la descripción le falta 1 carácter (mínimo 20).",
            e(1, paso1Completo.copy(descripcion = "a".repeat(19))).get("descripcion")
        )
        assertTrue(e(1, paso1Completo.copy(descripcion = "a".repeat(20))).isEmpty())
    }

    @Test
    fun elPaso1NoPideLaFotoNiLaRecompensa() {
        assertTrue(e(1, paso1Completo).isEmpty())   // sin foto en los datos y sin recompensa: igual está completo
    }

    // ---------------------------------------------------------------- paso 2

    @Test
    fun elPaso2VacioPideRecompensaFechaYHora() {
        assertEquals(listOf("recompensa", "fecha", "hora"), e(2, DatosReto()).keys.toList())
    }

    @Test
    fun laRecompensaDebeEstarEntre10Y5000() {
        assertTrue(e(2, completo.copy(recompensa = "9.99")).containsKey("recompensa"))
        assertTrue(e(2, completo.copy(recompensa = "5000.01")).containsKey("recompensa"))
        assertTrue(e(2, completo.copy(recompensa = "")).containsKey("recompensa"))
        assertTrue(e(2, completo.copy(recompensa = ".")).containsKey("recompensa"))
        assertTrue(e(2, completo.copy(recompensa = "10")).isEmpty())
        assertTrue(e(2, completo.copy(recompensa = "5000")).isEmpty())
        assertTrue(e(2, completo.copy(recompensa = "150.")).isEmpty())
    }

    @Test
    fun elPlazoDebeSerDeAlMenosUnaHora() {
        // hoy 1 de diciembre; el plazo es el mismo día a las 12:30 (media hora después de «ahora»)
        val hoy = utcMillis(2026, Calendar.DECEMBER, 1)
        val casi = completo.copy(fechaMillis = hoy, hora = 12, minuto = 30)
        assertEquals("El plazo debe ser al menos una hora después de ahora: elige una hora más tarde o un día posterior.", e(2, casi).get("fecha"))
        // justo una hora después: ya vale
        assertTrue(e(2, completo.copy(fechaMillis = hoy, hora = 13, minuto = 0)).isEmpty())
    }

    @Test
    fun elPlazoNoPuedeSerDeMasDeSesentaDias() {
        val lejos = completo.copy(fechaMillis = utcMillis(2027, Calendar.MARCH, 1))
        assertEquals("El plazo no puede ser a más de 60 días: elige un día más cercano.", e(2, lejos).get("fecha"))
        val sesentaDias = completo.copy(fechaMillis = utcMillis(2027, Calendar.JANUARY, 30), hora = 12, minuto = 0)
        assertTrue(e(2, sesentaDias).isEmpty())   // exactamente 60 días después de ahora
    }

    @Test
    fun siFaltaLaHoraNoSeRevisaElPlazo() {
        val sinHora = completo.copy(hora = null, minuto = null)
        assertEquals(listOf("hora"), e(2, sinHora).keys.toList())
    }

    @Test
    fun lasFechasSeCombinanEnLaZonaDelTelefono() {
        // día 10 de diciembre, 18:30 hora de México = 11 de diciembre, 00:30 UTC
        val esperado = utcMillis(2026, Calendar.DECEMBER, 11, 0, 30)
        assertEquals(esperado, limiteDelRetoMillis(diezDeDic, 18, 30, zona))
    }

    // ---------------------------------------------------------------- paso 3 y avance

    @Test
    fun elPaso3RevisaTodoLoDeLosPasosAnteriores() {
        assertEquals(
            listOf("titulo", "categoria", "descripcion", "recompensa", "fecha", "hora"),
            e(3, DatosReto()).keys.toList()
        )
        assertTrue(e(3, completo).isEmpty())
    }

    @Test
    fun siguienteSoloSeHabilitaConElPasoCompleto() {
        assertFalse(puedeAvanzarReto(1, DatosReto(), ahora, zona))
        assertTrue(puedeAvanzarReto(1, paso1Completo, ahora, zona))
        assertFalse(puedeAvanzarReto(2, paso1Completo, ahora, zona))
        assertTrue(puedeAvanzarReto(2, completo, ahora, zona))
    }

    @Test
    fun enElUltimoPasoYaNoHayMasPasosParaAvanzar() {
        assertFalse(puedeAvanzarReto(TOTAL_PASOS_RETO, completo, ahora, zona))
    }

    @Test
    fun alPublicarSeVuelveAlPrimerPasoConProblemas() {
        assertNull(primerPasoConErroresReto(completo, ahora, zona))
        assertEquals(1, primerPasoConErroresReto(completo.copy(titulo = "Hi"), ahora, zona))
        assertEquals(2, primerPasoConErroresReto(completo.copy(recompensa = "1"), ahora, zona))
        assertEquals(1, primerPasoConErroresReto(DatosReto(), ahora, zona))
    }

    // ---------------------------------------------------------------- navegación y textos

    @Test
    fun losPasosNuncaSalenDelRango() {
        assertEquals(2, pasoSiguienteReto(1))
        assertEquals(3, pasoSiguienteReto(3))
        assertEquals(1, pasoAnteriorReto(1))
        assertEquals(2, pasoAnteriorReto(3))
        assertEquals(1, pasoValidoReto(0))
        assertEquals(3, pasoValidoReto(9))
        assertEquals(2, pasoValidoReto(2))
    }

    @Test
    fun elIndicadorDiceElPasoYElTotal() {
        assertEquals("Paso 1 de 3", textoIndicadorPasoReto(1))
        assertEquals("Paso 3 de 3", textoIndicadorPasoReto(3))
        assertEquals("Qué necesitas", nombreDelPasoReto(1))
        assertEquals("Recompensa y plazo", nombreDelPasoReto(2))
        assertEquals("Revisa y publica", nombreDelPasoReto(3))
    }

    @Test
    fun losMensajesDicenCuantoFalta() {
        assertEquals("Escribe el título: mínimo 5 caracteres.", e(1, paso1Completo.copy(titulo = "")).get("titulo"))
        assertEquals("Al título le faltan 3 caracteres (mínimo 5).", e(1, paso1Completo.copy(titulo = "Hi")).get("titulo"))
        assertEquals("Al título le falta 1 carácter (mínimo 5).", e(1, paso1Completo.copy(titulo = "Hola")).get("titulo"))
        assertEquals("Escribe la descripción: mínimo 20 caracteres.", e(1, paso1Completo.copy(descripcion = "  ")).get("descripcion"))
        assertEquals("A la descripción le faltan 8 caracteres (mínimo 20).", e(1, paso1Completo.copy(descripcion = "a".repeat(12))).get("descripcion"))
        assertEquals("A la descripción le falta 1 carácter (mínimo 20).", e(1, paso1Completo.copy(descripcion = "a".repeat(19))).get("descripcion"))
    }

    @Test
    fun elMensajeDeLaRecompensaDiceSiEsBajaOAlta() {
        assertEquals("Escribe la recompensa: entre \$10 y \$5,000 MXN.", e(2, completo.copy(recompensa = "")).get("recompensa"))
        assertEquals("La recompensa es muy baja: el mínimo es \$10 MXN.", e(2, completo.copy(recompensa = "5")).get("recompensa"))
        assertEquals("La recompensa es muy alta: el máximo es \$5,000 MXN.", e(2, completo.copy(recompensa = "6000")).get("recompensa"))
    }

    // ---------------------------------------------------------------- borrador

    @Test
    fun soloSeGuardaBorradorSiHayAlgoEscrito() {
        assertFalse(hayContenidoParaBorradorReto(DatosReto()))
        assertFalse(hayContenidoParaBorradorReto(DatosReto(titulo = "   ")))
        assertTrue(hayContenidoParaBorradorReto(DatosReto(titulo = "Hola")))
        assertTrue(hayContenidoParaBorradorReto(DatosReto(descripcion = "algo")))
        assertTrue(hayContenidoParaBorradorReto(DatosReto(recompensa = "50")))
    }
}
