package com.example.crisalida

import com.example.crisalida.data.CompraItem
import com.example.crisalida.data.DETALLE_MAXIMO
import com.example.crisalida.data.MisComprasResponse
import com.example.crisalida.data.MotivoReembolso
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.SolicitudReembolsoRequest
import com.example.crisalida.data.SolicitudResumen
import com.example.crisalida.data.VentaConReembolso
import com.example.crisalida.data.VentasConReembolsoResponse
import com.example.crisalida.data.explicacionSolicitud
import com.example.crisalida.data.explicacionVenta
import com.example.crisalida.data.limpiarDetalle
import com.example.crisalida.data.mensajeDeErrorReembolso
import com.example.crisalida.data.mostrarBotonReembolso
import com.example.crisalida.data.motivoDe
import com.example.crisalida.data.motivosDisponibles
import com.example.crisalida.data.razonSinReembolso
import com.example.crisalida.data.resumenCompraParaVoz
import com.example.crisalida.data.textoEstadoSolicitud
import com.example.crisalida.data.textoEstadoVenta
import com.example.crisalida.data.textoFechaCorta
import com.example.crisalida.data.textoPlazos
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReembolsosTest {
    private val gson = Gson()

    private fun compra(
        puede: Boolean = true, motivoNo: String? = null, vigentes: List<String> = listOf("arrepentimiento", "falta_de_entrega"),
        metodo: String = "tarjeta", solicitud: SolicitudResumen? = null
    ) = CompraItem(
        pedidoId = "p1", publicacion = "Clases de guitarra", vendedora = "Ana", metodo = metodo, totalCentavos = 10800, precioCentavos = 10000,
        comisionCentavos = 800, pagadoEn = "2026-12-01T18:00:00+00:00", puedeSolicitar = puede, motivoNo = motivoNo,
        motivosVigentes = vigentes, arrepentimientoHasta = "2026-12-03T18:00:00+00:00", faltaDeEntregaHasta = "2026-12-08T18:00:00+00:00",
        solicitud = solicitud
    )

    @Test fun leeLaRespuestaDeMisCompras() {
        val json = """{"compras":[{"pedido_id":"p1","publicacion":"Clases","vendedora":"Ana","pedido_estado":"pagado","pago_estado":"pagado",
            "metodo":"tarjeta","precio_centavos":10000,"comision_centavos":800,"total_centavos":10800,"pagado_en":"2026-12-01T18:00:00+00:00",
            "puede_solicitar":true,"motivo_no":null,"motivos_vigentes":["arrepentimiento"],"arrepentimiento_hasta":"2026-12-03T18:00:00+00:00",
            "falta_de_entrega_hasta":"2026-12-08T18:00:00+00:00","solicitud":{"id":"r1","motivo":"arrepentimiento","estado":"rechazado","motivo_rechazo":"Ya usaste el servicio","reembolsado_centavos":null}}]}"""
        val c = gson.fromJson(json, MisComprasResponse::class.java).compras.single()
        assertEquals("p1", c.pedidoId)
        assertEquals(10800, c.totalCentavos)
        assertTrue(c.puedeSolicitar)
        assertEquals(listOf("arrepentimiento"), c.motivosVigentes)
        assertEquals("rechazado", c.solicitud?.estado)
        assertEquals("Ya usaste el servicio", c.solicitud?.motivoRechazo)
    }

    @Test fun lasSolicitudesSeEnvianConLosNombresDelServidor() {
        val json = gson.toJson(SolicitudReembolsoRequest("falta_de_entrega", "No llegó"))
        assertTrue(json.contains("\"motivo\":\"falta_de_entrega\""))
        assertTrue(json.contains("\"detalle\":\"No llegó\""))
    }

    @Test fun leeLasVentasConReembolsoDeLaVendedora() {
        val json = """{"ventas":[{"pedido_id":"p9","publicacion":"Pulsera","estado":"reembolsado","en_curso":false,"precio_centavos":5000,
            "causa":"falla_vendedora","descuento_centavos":300,"solicitado_en":"2026-12-01T10:00:00+00:00","resuelto_en":"2026-12-02T10:00:00+00:00"}]}"""
        val v = gson.fromJson(json, VentasConReembolsoResponse::class.java).ventas.single()
        assertEquals(300, v.descuentoCentavos)
        assertFalse(v.enCurso)
    }

    @Test fun losMotivosVanEnOrdenFijoYSoloLosVigentes() {
        assertEquals(listOf(MotivoReembolso.ARREPENTIMIENTO, MotivoReembolso.FALTA_DE_ENTREGA), motivosDisponibles(listOf("falta_de_entrega", "arrepentimiento")))
        assertEquals(listOf(MotivoReembolso.FALTA_DE_ENTREGA), motivosDisponibles(listOf("falta_de_entrega", "raro")))
        assertTrue(motivosDisponibles(emptyList()).isEmpty())
        assertEquals(MotivoReembolso.ARREPENTIMIENTO, motivoDe("arrepentimiento"))
        assertNull(motivoDe("otro"))
    }

    @Test fun elDetalleSeLimpiaYSeCorta() {
        assertNull(limpiarDetalle("   "))
        assertEquals("hola", limpiarDetalle("  hola \n"))
        assertEquals(DETALLE_MAXIMO, limpiarDetalle("a".repeat(900))?.length)
    }

    @Test fun elBotonSoloApareceSiElServidorLoPermite() {
        assertTrue(mostrarBotonReembolso(compra()))
        assertFalse(mostrarBotonReembolso(compra(puede = false, motivoNo = "Ya pasó el plazo para pedir un reembolso", vigentes = emptyList())))
        assertFalse(mostrarBotonReembolso(compra(puede = true, vigentes = emptyList())))
    }

    @Test fun fueraDePlazoOEnOxxoSeExplicaPorQue() {
        assertEquals("Ya pasó el plazo para pedir un reembolso",
            razonSinReembolso(compra(puede = false, motivoNo = "Ya pasó el plazo para pedir un reembolso", vigentes = emptyList())))
        assertEquals("Los pagos en OXXO no se pueden reembolsar.",
            razonSinReembolso(compra(puede = false, motivoNo = "x", vigentes = emptyList(), metodo = "oxxo")))
        assertEquals("Este pedido ya no se puede reembolsar.", razonSinReembolso(compra(puede = false, vigentes = emptyList())))
        assertNull(razonSinReembolso(compra()))
    }

    @Test fun conSolicitudEnCursoNoSeDaUnaRazonAparte() {
        val enRevision = SolicitudResumen(id = "r", motivo = "arrepentimiento", estado = "solicitado")
        assertNull(razonSinReembolso(compra(puede = false, motivoNo = "Ya tienes una solicitud de reembolso en revisión", vigentes = emptyList(), solicitud = enRevision)))
    }

    @Test fun cadaEstadoSeEscribeConTexto() {
        assertEquals("En revisión", textoEstadoSolicitud("solicitado"))
        assertEquals("Aprobada y reembolsada", textoEstadoSolicitud("reembolsado"))
        assertEquals("Rechazada", textoEstadoSolicitud("rechazado"))
        assertTrue(textoEstadoSolicitud("aprobado").startsWith("Aprobada"))
    }

    @Test fun siSeRechazaSeMuestraElMotivo() {
        val t = explicacionSolicitud(SolicitudResumen(estado = "rechazado", motivoRechazo = "Ya usaste el servicio"))
        assertTrue(t.contains("Ya usaste el servicio"))
        assertFalse(explicacionSolicitud(SolicitudResumen(estado = "rechazado")).contains("Motivo"))
    }

    @Test fun elReembolsoHechoDiceCuantoSeDevolvioYAvisaDeLasTransferencias() {
        val s = SolicitudResumen(estado = "reembolsado", reembolsadoCentavos = 10000)
        assertTrue(explicacionSolicitud(s, "tarjeta").contains("$100.00"))
        assertFalse(explicacionSolicitud(s, "tarjeta").contains("5 días hábiles"))
        assertTrue(explicacionSolicitud(s, "transferencia").contains("5 días hábiles"))
    }

    @Test fun lasFechasSeLeenEnHoraDeMexico() {
        // 2026-12-03T05:00Z = 2 de diciembre a las 23:00 en la Ciudad de México
        assertEquals("miércoles 2 de diciembre", textoFechaCorta("2026-12-03T05:00:00+00:00"))
        assertNull(textoFechaCorta("no es fecha"))
        assertNull(textoFechaCorta(null))
    }

    @Test fun losPlazosSoloMencionanLosMotivosVigentes() {
        val ambos = textoPlazos(compra())
        assertNotNull(ambos)
        assertTrue(ambos!!.contains("arrepentimiento") && ambos.contains("falta de entrega"))
        val solo = textoPlazos(compra(vigentes = listOf("falta_de_entrega")))!!
        assertFalse(solo.contains("arrepentimiento"))
        assertNull(textoPlazos(compra(vigentes = emptyList())))
    }

    @Test fun elResumenParaVozIncluyeProductoMontoYReembolso() {
        val t = resumenCompraParaVoz(compra(solicitud = SolicitudResumen(estado = "solicitado")))
        assertTrue(t.contains("Clases de guitarra"))
        assertTrue(t.contains("108 pesos"))
        assertTrue(t.contains("En revisión"))
    }

    @Test fun laVendedoraVeSiHayReembolsoEnCursoYSiSeLeDescuenta() {
        val enCurso = VentaConReembolso(pedidoId = "p", estado = "solicitado", enCurso = true, precioCentavos = 5000)
        assertEquals("Reembolso en curso", textoEstadoVenta(enCurso))
        assertTrue(explicacionVenta(enCurso).contains("no se te transfiere"))
        val conDescuento = VentaConReembolso(pedidoId = "p", estado = "reembolsado", precioCentavos = 5000, descuentoCentavos = 300)
        assertEquals("Reembolsada", textoEstadoVenta(conDescuento))
        assertTrue(explicacionVenta(conDescuento).contains("$3.00"))
        assertTrue(explicacionVenta(conDescuento.copy(descuentoCentavos = 0)).contains("No se te descuenta nada"))
    }

    @Test fun losErroresDelServidorSeMuestranTalCual() {
        assertEquals("Ya pasó el plazo", mensajeDeErrorReembolso(ResultadoApi.Error("Ya pasó el plazo", codigoHttp = 409)))
        assertTrue(mensajeDeErrorReembolso(ResultadoApi.Error("x", sinConexion = true)).contains("internet"))
        assertEquals("No encontramos ese pedido.", mensajeDeErrorReembolso(ResultadoApi.Error("Not found", codigoHttp = 404)))
    }
}
