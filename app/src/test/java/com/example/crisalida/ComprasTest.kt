package com.example.crisalida

import com.example.crisalida.data.CompraRequest
import com.example.crisalida.data.CompraResponse
import com.example.crisalida.data.ResultadoPedido
import com.example.crisalida.data.claveParaReintentar
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.interpretarPedido
import com.example.crisalida.data.nuevaClaveDeCompra
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.textoPorcentaje
import com.google.gson.Gson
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
        assertEquals(ResultadoPedido.CANCELADO, interpretarPedido("vencido", false))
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
}
