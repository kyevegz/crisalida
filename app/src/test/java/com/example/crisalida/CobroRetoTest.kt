package com.example.crisalida

import com.example.crisalida.data.AceptacionPublicadaDto
import com.example.crisalida.data.CobroRetoRequest
import com.example.crisalida.data.InstruccionesPago
import com.example.crisalida.data.MisRetosPublicadosResponse
import com.example.crisalida.data.PasoDeCobro
import com.example.crisalida.data.TonoDeCobro
import com.example.crisalida.data.ValidacionEntregaResponse
import com.example.crisalida.data.descripcionBotonAceptar
import com.example.crisalida.data.descripcionDeCobro
import com.example.crisalida.data.esRetoConRecompensa
import com.example.crisalida.data.estadoDeCobro
import com.example.crisalida.data.estadoDeCobroDelReto
import com.example.crisalida.data.pasoDeCobro
import com.example.crisalida.data.textoBotonAceptar
import com.example.crisalida.data.textoPagoConfirmado
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pagar un reto con recompensa al validar la entrega (issue 13.13b). Todo se prueba sin celular. */
class CobroRetoTest {
    private val gson = Gson()

    private fun entrega(estado: String, cobro: String?) =
        AceptacionPublicadaDto(aceptacionId = "a1", estado = estado, seudonimo = "Mariposa", cobro = cobro)

    // ---------- ¿se cobra?

    @Test fun soloSeCobraSiHayRecompensa() {
        assertFalse(esRetoConRecompensa(0.0))
        assertFalse(esRetoConRecompensa(0.004))          // menos de un centavo: el servidor tampoco cobra
        assertTrue(esRetoConRecompensa(0.01))
        assertTrue(esRetoConRecompensa(150.0))
    }

    @Test fun elBotonDiceQueAceptarCobra() {
        assertEquals("Validar", textoBotonAceptar(0.0, null))
        assertEquals("Aceptar y pagar", textoBotonAceptar(150.0, null))
        assertEquals("Aceptar y pagar", textoBotonAceptar(150.0, "fallido"))
        assertEquals("Continuar pago", textoBotonAceptar(150.0, "pendiente"))
        assertTrue(descripcionBotonAceptar(150.0, null, "Mariposa").contains("cobra"))
        assertEquals("Validar la entrega de Mariposa", descripcionBotonAceptar(0.0, null, "Mariposa"))
        assertTrue(descripcionBotonAceptar(150.0, "pendiente", "Mariposa").contains("pago"))
    }

    // ---------- qué hacer con la respuesta de validar

    @Test fun unRetoSinRecompensaQuedaValidadoAlInstante() {
        val r = gson.fromJson("""{"aceptacion_id":"a1","estado":"validado","flores_otorgadas":5}""", ValidacionEntregaResponse::class.java)
        assertEquals(PasoDeCobro.VALIDADA, pasoDeCobro(r))
        assertEquals(5, r.floresOtorgadas)
    }

    @Test fun conTarjetaSeAbreLaHojaDePagoConElClientSecret() {
        val json = """{"aceptacion_id":"a1","estado":"pendiente_de_pago","flores_otorgadas":0,"pedido_id":"p1","metodo":"tarjeta",
            "moneda":"MXN","precio_centavos":15000,"comision_centavos":1200,"total_centavos":16200,"client_secret":"pi_1_secret_x"}"""
        val r = gson.fromJson(json, ValidacionEntregaResponse::class.java)
        assertEquals(PasoDeCobro.PAGAR_CON_TARJETA, pasoDeCobro(r))
        assertEquals("pi_1_secret_x", r.clientSecret)
        assertEquals(16200, r.totalCentavos)
        assertEquals("p1", r.pedidoId)
    }

    @Test fun sinClientSecretNoSeAbreLaHoja() {
        val r = ValidacionEntregaResponse(estado = "pendiente_de_pago", pedidoId = "p1", metodo = "tarjeta", clientSecret = " ")
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(r))
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(r.copy(clientSecret = "pi_x", pedidoId = null)))
    }

    @Test fun conOxxoOTransferenciaSeMuestraLaFicha() {
        val ficha = InstruccionesPago(tipo = "oxxo", referencia = "12345678901234")
        val oxxo = ValidacionEntregaResponse(estado = "pendiente_de_pago", pedidoId = "p1", metodo = "oxxo", instrucciones = ficha)
        assertEquals(PasoDeCobro.MOSTRAR_FICHA, pasoDeCobro(oxxo))
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(oxxo.copy(instrucciones = null)))
        val spei = oxxo.copy(metodo = "transferencia", instrucciones = InstruccionesPago(tipo = "transferencia", clabe = "646180", referencia = "99"))
        assertEquals(PasoDeCobro.MOSTRAR_FICHA, pasoDeCobro(spei))
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(spei.copy(instrucciones = InstruccionesPago(tipo = "transferencia", referencia = "99"))))
    }

    @Test fun unEstadoQueNoSeEntiendeNoSeTomaComoPago() {
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(ValidacionEntregaResponse(estado = "otra_cosa")))
        assertEquals(PasoDeCobro.INCOMPLETA, pasoDeCobro(ValidacionEntregaResponse()))
    }

    @Test fun laRespuestaSinMetodoSeTomaComoTarjeta() {
        val r = ValidacionEntregaResponse(estado = "pendiente_de_pago", pedidoId = "p1", metodo = null, clientSecret = "pi_x")
        assertEquals(PasoDeCobro.PAGAR_CON_TARJETA, pasoDeCobro(r))
    }

    // ---------- lo que se manda

    @Test fun elCuerpoDeValidarSoloLlevaLoNecesario() {
        assertEquals("{\"metodo\":\"tarjeta\"}", gson.toJson(CobroRetoRequest()))
        assertEquals(
            "{\"metodo\":\"oxxo\",\"nombre\":\"Ana\",\"correo\":\"a@b.mx\"}",
            gson.toJson(CobroRetoRequest("oxxo", "Ana", "a@b.mx"))
        )
    }

    // ---------- el estado del pago

    @Test fun elPagoSeMuestraPendientePagadoOLiberado() {
        assertEquals("Pago pendiente", estadoDeCobro("entregado", "pendiente")?.titulo)
        assertEquals(TonoDeCobro.PENDIENTE, estadoDeCobro("entregado", "pendiente")?.tono)
        assertEquals("Pagado", estadoDeCobro("validado", "entregado")?.titulo)
        assertEquals(TonoDeCobro.PAGADO, estadoDeCobro("validado", "entregado")?.tono)
        assertEquals("Liberado", estadoDeCobro("validado", "completado")?.titulo)
        assertEquals(TonoDeCobro.LIBERADO, estadoDeCobro("validado", "completado")?.tono)
        assertEquals("Reembolsado", estadoDeCobro("validado", "reembolsado")?.titulo)
    }

    @Test fun unPagoQueFalloOVencioSeAvisaYSePuedeReintentar() {
        listOf("fallido", "vencido", "cancelado").forEach {
            val e = estadoDeCobro("entregado", it)
            assertEquals("El pago no se completó", e?.titulo)
            assertEquals(TonoDeCobro.PROBLEMA, e?.tono)
            assertTrue(e!!.explicacion.contains("No se te cobró"))
        }
        // si la entrega ya no está pendiente (por ejemplo ya se validó con otro pago) el viejo fallo no se muestra
        assertNull(estadoDeCobro("validado", "fallido"))
    }

    @Test fun sinCobroNoSeMuestraNada() {
        assertNull(estadoDeCobro("entregado", null))
        assertNull(estadoDeCobro("entregado", ""))
        assertNull(estadoDeCobro("validado", "algo_nuevo"))
    }

    @Test fun elRetoMuestraElPagoDeLaEntregaQueCuenta() {
        assertNull(estadoDeCobroDelReto(emptyList()))
        assertNull(estadoDeCobroDelReto(listOf(entrega("aceptado", "cancelado"))))      // una entrega que volvió a «aceptado» no cuenta
        assertEquals("Pagado", estadoDeCobroDelReto(listOf(entrega("aceptado", null), entrega("validado", "entregado")))?.titulo)
    }

    @Test fun elEstadoDelPagoSeLeeConPalabras() {
        val e = estadoDeCobro("validado", "completado")!!
        assertTrue(descripcionDeCobro(e).startsWith("Pago: Liberado."))
    }

    @Test fun elMensajeDeConfirmacionNombraLaEntregaYElDinero() {
        val t = textoPagoConfirmado("Mariposa", "Pasar tickets")
        assertTrue(t.contains("Mariposa") && t.contains("«Pasar tickets»") && t.contains("custodia"))
    }

    // ---------- lo que manda GET /retos/publicados

    @Test fun lasAceptacionesTraenElEstadoDelCobro() {
        val json = """{"retos":[{"reto_id":"r1","titulo":"T","compensacion":150.0,"estado":"asignado","categoria":"x",
            "aceptaciones":[{"aceptacion_id":"a1","estado":"entregado","seudonimo":"Mariposa","cobro":"pendiente"},
                            {"aceptacion_id":"a2","estado":"aceptado","seudonimo":"Oruga"}]}]}"""
        val r = gson.fromJson(json, MisRetosPublicadosResponse::class.java)
        val a = r.retos.single().aceptaciones
        assertEquals("pendiente", a[0].cobro)
        assertNull(a[1].cobro)
        assertNotNull(estadoDeCobroDelReto(a))
    }
}
