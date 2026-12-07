package com.example.crisalida

import com.example.crisalida.data.AVISO_SIN_REEMBOLSO
import com.example.crisalida.data.AlAbrir
import com.example.crisalida.data.CompraRequest
import com.example.crisalida.data.CompraResponse
import com.example.crisalida.data.EstadoCompraResponse
import com.example.crisalida.data.InstruccionesPago
import com.example.crisalida.data.MetodoPago
import com.example.crisalida.data.ResultadoPedido
import com.example.crisalida.data.claveParaReintentar
import com.example.crisalida.data.correoValidoParaOxxo
import com.example.crisalida.data.decidirAlAbrir
import com.example.crisalida.data.fichaCompleta
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.formatearReferencia
import com.example.crisalida.data.interpretarPedido
import com.example.crisalida.data.metodoDe
import com.example.crisalida.data.metodosOfrecidos
import com.example.crisalida.data.montoParaCopiar
import com.example.crisalida.data.nombreValidoParaOxxo
import com.example.crisalida.data.nuevaClaveDeCompra
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.puedePagar
import com.example.crisalida.data.referenciaParaVoz
import com.example.crisalida.data.textoEstadoPedido
import com.example.crisalida.data.textoPorcentaje
import com.example.crisalida.data.textoVencimiento
import com.google.gson.Gson
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de la compra con tarjeta (issue 13.7b): montos, textos para voz, resultado del pedido y claves de reintento. */
class ComprasTest {

    @Test
    fun losMontosSeMuestranEnPesos() {
        assertEquals("$270.00", formatearPesos(27000))
        assertEquals("$21.60", formatearPesos(2160))
        assertEquals("$1,234.50", formatearPesos(123450))
        assertEquals("$0.05", formatearPesos(5))
    }

    @Test
    fun elPorcentajeSeEscribeSinCerosDeMas() {
        assertEquals("8 %", textoPorcentaje(8.0))
        assertEquals("8.5 %", textoPorcentaje(8.5))
    }

    @Test
    fun losMontosSeLeenBienConTalkBack() {
        assertEquals("270 pesos", pesosParaVoz(27000))
        assertEquals("1 peso", pesosParaVoz(100))
        assertEquals("291 pesos con 60 centavos", pesosParaVoz(29160))
    }

    @Test
    fun soloElServidorPuedeDecirQueYaSePago() {
        assertEquals(ResultadoPedido.PAGADO, interpretarPedido("entregado", true))
        assertEquals(ResultadoPedido.PAGADO, interpretarPedido("completado", false))
        // pendiente = la hoja de pago se cerró pero el servidor aún no confirma: NO es éxito
        assertEquals(ResultadoPedido.ESPERANDO, interpretarPedido("pendiente", false))
        assertEquals(ResultadoPedido.ESPERANDO, interpretarPedido(null, false))
        assertEquals(ResultadoPedido.ESPERANDO, interpretarPedido("algo_nuevo", false))
    }

    @Test
    fun losPagosRechazadosOCanceladosSeExplican() {
        assertEquals(ResultadoPedido.RECHAZADO, interpretarPedido("fallido", false))
        assertEquals(ResultadoPedido.CANCELADO, interpretarPedido("cancelado", false))
        assertEquals(ResultadoPedido.VENCIDO, interpretarPedido("vencido", false))     // ficha de OXXO o transferencia sin pagar
    }

    @Test
    fun reintentarConUnPedidoPendienteUsaLaMismaClaveYNoCobraDosVeces() {
        val clave = nuevaClaveDeCompra()
        assertEquals(clave, claveParaReintentar(clave, ResultadoPedido.ESPERANDO))
    }

    @Test
    fun siElPedidoYaFalloOSeCanceloSeEmpiezaUnoNuevo() {
        val clave = nuevaClaveDeCompra()
        assertNotEquals(clave, claveParaReintentar(clave, ResultadoPedido.RECHAZADO))
        assertNotEquals(clave, claveParaReintentar(clave, ResultadoPedido.CANCELADO))
        assertNotEquals(clave, claveParaReintentar(clave, ResultadoPedido.VENCIDO))
    }

    @Test
    fun lasClavesNuevasSonDistintas() {
        assertNotEquals(nuevaClaveDeCompra(), nuevaClaveDeCompra())
    }

    @Test
    fun laRespuestaDelServidorSeLeeConSusNombresReales() {
        val json = """{"pedido_id":"p1","pago_id":"g1","payment_intent_id":"pi_1","moneda":"MXN",
            "precio_centavos":27000,"comision_centavos":2160,"total_centavos":29160,"client_secret":"pi_1_secret_x"}"""
        val r = Gson().fromJson(json, CompraResponse::class.java)
        assertEquals("p1", r.pedidoId)
        assertEquals(29160, r.totalCentavos)
        assertEquals(r.precioCentavos + r.comisionCentavos, r.totalCentavos)
        assertEquals("pi_1_secret_x", r.clientSecret)
    }

    @Test
    fun laPeticionSoloLlevaLaPublicacionYElMetodo() {
        val json = Gson().toJson(CompraRequest("abc"))
        assertTrue(json.contains("\"publicacion_id\":\"abc\""))
        assertTrue(json.contains("\"metodo\":\"tarjeta\""))
    }

    // ---------------------------------------------------------------- OXXO y transferencia (13.8b)

    @Test
    fun soloSeOfrecenLosMetodosQueElServidorPermiteEnElOrdenDeSiempre() {
        assertEquals(listOf(MetodoPago.TARJETA, MetodoPago.OXXO, MetodoPago.TRANSFERENCIA),
            metodosOfrecidos(listOf("transferencia", "tarjeta", "oxxo")))
        // un total mayor a $10,000: el servidor ya no manda OXXO y la app no lo inventa
        assertEquals(listOf(MetodoPago.TARJETA, MetodoPago.TRANSFERENCIA), metodosOfrecidos(listOf("tarjeta", "transferencia")))
        assertEquals(listOf(MetodoPago.TARJETA), metodosOfrecidos(listOf("tarjeta")))
    }

    @Test
    fun sinMetodosDelServidorNoSeOfreceNada() {
        assertEquals(emptyList<MetodoPago>(), metodosOfrecidos(emptyList()))
        assertEquals(emptyList<MetodoPago>(), metodosOfrecidos(listOf("bitcoin", "efectivo")))      // claves que la app no conoce
    }

    @Test
    fun cadaMetodoSeReconocePorSuClave() {
        assertEquals(MetodoPago.OXXO, metodoDe("oxxo"))
        assertNull(metodoDe("bitcoin"))
        assertNull(metodoDe(null))
        assertFalse(MetodoPago.TARJETA.esDiferido)
        assertTrue(MetodoPago.OXXO.esDiferido && MetodoPago.TRANSFERENCIA.esDiferido)
    }

    @Test
    fun elAvisoDeQueOxxoNoSeReembolsaEstaEscritoYSeExigeAceptarlo() {
        assertTrue(AVISO_SIN_REEMBOLSO.contains("OXXO") && AVISO_SIN_REEMBOLSO.contains("no se reembolsan"))
        assertFalse(puedePagar(MetodoPago.OXXO, "Ana Pérez", "ana@correo.com", aceptoSinReembolso = false))
        assertTrue(puedePagar(MetodoPago.OXXO, "Ana Pérez", "ana@correo.com", aceptoSinReembolso = true))
    }

    @Test
    fun oxxoPideNombreYCorreoValidosPeroLosOtrosMetodosNo() {
        assertFalse(puedePagar(MetodoPago.OXXO, "", "ana@correo.com", true))
        assertFalse(puedePagar(MetodoPago.OXXO, "   ", "ana@correo.com", true))
        assertFalse(puedePagar(MetodoPago.OXXO, "Ana", "ana", true))
        assertTrue(puedePagar(MetodoPago.TARJETA, "", "", false))
        assertTrue(puedePagar(MetodoPago.TRANSFERENCIA, "", "", false))
    }

    @Test
    fun elNombreYElCorreoSiguenLaMismaReglaQueElServidor() {
        assertTrue(nombreValidoParaOxxo("Ana Pérez Núñez"))
        assertTrue(nombreValidoParaOxxo("x".repeat(100)))
        assertFalse(nombreValidoParaOxxo("x".repeat(101)))
        assertFalse(nombreValidoParaOxxo(""))
        assertTrue(correoValidoParaOxxo("ana.perez@example.com"))
        assertTrue(correoValidoParaOxxo("  ana@correo.mx  "))
        assertFalse(correoValidoParaOxxo("sin-arroba"))
        assertFalse(correoValidoParaOxxo("a@b"))
        assertFalse(correoValidoParaOxxo("a b@c.com"))
    }

    @Test
    fun laReferenciaSeAgrupaDeCuatroEnCuatroYSeLeeDigitoPorDigito() {
        assertEquals("1234 5678 9012 34", formatearReferencia("12345678901234"))
        assertEquals("1234 5678 9012 34", formatearReferencia("1234 5678 9012 34"))
        assertEquals("6461 8011 1812 3456 78", formatearReferencia("646180111812345678"))
        assertEquals("1 2 3 4, 5 6 7 8", referenciaParaVoz("12345678"))
        assertEquals("1 2 3 4, 5 6", referenciaParaVoz("1234 56"))
    }

    @Test
    fun elMontoParaCopiarVaSinSignoNiComas() {
        assertEquals("291.60", montoParaCopiar(29160))
        assertEquals("10000.00", montoParaCopiar(1_000_000))
        assertEquals("10.05", montoParaCopiar(1005))
    }

    @Test
    fun elVencimientoSeEscribeEnHoraDeLaCiudadDeMexico() {
        // 05:59 UTC del 12 de diciembre = 23:59 del 11 en la Ciudad de México (UTC-6); la ficha de OXXO vence a esa hora
        assertEquals("viernes 11 de diciembre a las 23:59", textoVencimiento("2026-12-12T05:59:00+00:00"))
        assertEquals("viernes 11 de diciembre a las 23:59", textoVencimiento("2026-12-12T05:59:00.123456+00:00"))   // con microsegundos, como los manda Python
    }

    @Test
    fun siElVencimientoNoSePuedeLeerSimplementeNoSeMuestra() {
        assertNull(textoVencimiento(null))
        assertNull(textoVencimiento(""))
        assertNull(textoVencimiento("pronto"))
    }

    @Test
    fun elEstadoDelPedidoSeEscribeComoLoLeeLaCompradora() {
        assertEquals("Pendiente de pago", textoEstadoPedido(ResultadoPedido.ESPERANDO))
        assertEquals("Pagado", textoEstadoPedido(ResultadoPedido.PAGADO))
        assertEquals("Vencido", textoEstadoPedido(ResultadoPedido.VENCIDO))
    }

    @Test
    fun unaFichaSoloSirveSiTraeLoNecesarioParaPagar() {
        assertTrue(fichaCompleta(InstruccionesPago(tipo = "oxxo", referencia = "12345678901234")))
        assertFalse(fichaCompleta(InstruccionesPago(tipo = "oxxo", referencia = "")))
        assertTrue(fichaCompleta(InstruccionesPago(tipo = "transferencia", clabe = "646180111812345678", referencia = "REF1")))
        assertFalse(fichaCompleta(InstruccionesPago(tipo = "transferencia", clabe = null, referencia = "REF1")))
        assertFalse(fichaCompleta(InstruccionesPago(tipo = "otra", referencia = "1")))
        assertFalse(fichaCompleta(null))
    }

    @Test
    fun alAbrirSeRetomaUnaFichaPendienteYNoSeCreaOtra() {
        val ficha = InstruccionesPago(tipo = "oxxo", referencia = "12345678901234")
        val pendiente = EstadoCompraResponse(pedidoId = "p1", estado = "pendiente", metodo = "oxxo", instrucciones = ficha)
        assertEquals(AlAbrir.MOSTRAR_PENDIENTE, decidirAlAbrir(pendiente))
        // aunque Stripe no haya devuelto la ficha en este momento, el pedido sigue pendiente y no se crea otro
        assertEquals(AlAbrir.MOSTRAR_PENDIENTE, decidirAlAbrir(pendiente.copy(instrucciones = null)))
        assertEquals(AlAbrir.MOSTRAR_PENDIENTE, decidirAlAbrir(pendiente.copy(metodo = "transferencia")))
    }

    @Test
    fun alAbrirUnPedidoPagadoSeDiceQueYaSePago() {
        assertEquals(AlAbrir.YA_PAGADO, decidirAlAbrir(EstadoCompraResponse(estado = "entregado", pagado = true, metodo = "oxxo")))
    }

    @Test
    fun alAbrirUnaFichaVencidaSeAvisaYSePuedeGenerarOtra() {
        assertEquals(AlAbrir.FICHA_VENCIDA, decidirAlAbrir(EstadoCompraResponse(estado = "vencido", metodo = "oxxo")))
    }

    @Test
    fun alAbrirSeEmpiezaDeCeroSiNoHayNadaQueRetomar() {
        assertEquals(AlAbrir.EMPEZAR, decidirAlAbrir(null))
        assertEquals(AlAbrir.EMPEZAR, decidirAlAbrir(EstadoCompraResponse(estado = "cancelado", metodo = "oxxo")))
        assertEquals(AlAbrir.EMPEZAR, decidirAlAbrir(EstadoCompraResponse(estado = "fallido", metodo = "tarjeta")))
        // una compra con tarjeta a medias no se retoma: la anterior se cancela sola
        assertEquals(AlAbrir.EMPEZAR, decidirAlAbrir(EstadoCompraResponse(estado = "pendiente", metodo = "tarjeta")))
    }

    @Test
    fun laFichaDeOxxoSeLeeConSusNombresReales() {
        val json = """{"pedido_id":"p1","pago_id":"g1","payment_intent_id":"pi_1","metodo":"oxxo","moneda":"MXN",
            "precio_centavos":25000,"comision_centavos":2000,"total_centavos":27000,"vence_en":"2026-12-12T05:59:00+00:00",
            "estado":"pendiente","instrucciones":{"tipo":"oxxo","referencia":"12345678901234",
            "url":"https://payments.stripe.com/oxxo/voucher/x","vence_en":"2026-12-12T05:59:00+00:00"}}"""
        val r = Gson().fromJson(json, CompraResponse::class.java)
        assertEquals("oxxo", r.metodo)
        assertEquals("", r.clientSecret)                                 // OXXO no trae client_secret
        assertEquals("12345678901234", r.instrucciones?.referencia)
        assertEquals("2026-12-12T05:59:00+00:00", r.venceEn)
        assertTrue(fichaCompleta(r.instrucciones))
    }

    @Test
    fun lasInstruccionesDeTransferenciaSeLeenConSusNombresReales() {
        val json = """{"pedido_id":"p1","metodo":"transferencia","total_centavos":29160,"instrucciones":{"tipo":"transferencia",
            "clabe":"646180111812345678","banco":"STP","referencia":"REF123","url":"https://payments.stripe.com/bank/x"}}"""
        val r = Gson().fromJson(json, CompraResponse::class.java)
        assertEquals("646180111812345678", r.instrucciones?.clabe)
        assertEquals("STP", r.instrucciones?.banco)
        assertEquals("REF123", r.instrucciones?.referencia)
    }

    @Test
    fun elEstadoDeUnaFichaPendienteTraeLaFichaDeNuevo() {
        val json = """{"pedido_id":"p1","estado":"pendiente","pago_estado":"pendiente","metodo":"oxxo","total_centavos":27000,
            "pagado":false,"vence_en":"2026-12-12T05:59:00+00:00","instrucciones":{"tipo":"oxxo","referencia":"12345678901234"}}"""
        val r = Gson().fromJson(json, EstadoCompraResponse::class.java)
        assertFalse(r.pagado)
        assertEquals("oxxo", r.metodo)
        assertEquals("12345678901234", r.instrucciones?.referencia)
    }

    @Test
    fun unaRespuestaDeTarjetaSinCamposNuevosSigueLeyendose() {
        val r = Gson().fromJson("""{"pedido_id":"p1","estado":"entregado","pago_estado":"pagado","total_centavos":27000,"pagado":true}""",
            EstadoCompraResponse::class.java)
        assertTrue(r.pagado)
        assertEquals("tarjeta", r.metodo)
        assertNull(r.instrucciones)
    }

    @Test
    fun soloOxxoMandaNombreYCorreoAlServidor() {
        val oxxo = Gson().toJson(CompraRequest("abc", "oxxo", nombre = "Ana", correo = "ana@correo.com"))
        assertTrue(oxxo.contains("\"nombre\":\"Ana\"") && oxxo.contains("\"correo\":\"ana@correo.com\""))
        assertTrue(oxxo.contains("\"metodo\":\"oxxo\""))
        val transferencia = Gson().toJson(CompraRequest("abc", "transferencia"))
        assertFalse(transferencia.contains("nombre") || transferencia.contains("correo"))
    }
}
