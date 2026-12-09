package com.example.crisalida

import com.example.crisalida.data.GrupoVenta
import com.example.crisalida.data.MisVentasResponse
import com.example.crisalida.data.ReembolsoDeVenta
import com.example.crisalida.data.ResumenVentas
import com.example.crisalida.data.VentaItem
import com.example.crisalida.data.cuantasEnGrupo
import com.example.crisalida.data.etiquetaEstadoVenta
import com.example.crisalida.data.etiquetaFiltroVenta
import com.example.crisalida.data.explicacionDeVenta
import com.example.crisalida.data.resumenVentaParaVoz
import com.example.crisalida.data.textoSinVentas
import com.example.crisalida.data.textoTotalVentas
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** «Mis ventas» (issue 15.6b): lo que responde el servidor (15.1a) y lo que dice cada tarjeta. */
class VentasTest {
    private fun venta(grupo: String, estado: String, reembolso: ReembolsoDeVenta? = null, precio: Int? = 25000,
                      retenidoHasta: String? = null, liberadoEn: String? = null) =
        VentaItem(pedidoId = "p1", publicacion = "Pulsera", grupo = grupo, estado = estado, precioCentavos = precio,
            retenidoHasta = retenidoHasta, liberadoEn = liberadoEn, reembolso = reembolso)

    // ---- el contrato con el servidor

    @Test
    fun laRespuestaDelServidorSeLeeCompleta() {
        val json = """{"resumen":{"por_pagar":0,"en_curso":1,"concluidas":4,"reembolsadas":0,"sin_efecto":1,"total":6},
            "ventas":[{"pedido_id":"abc","tipo":"reto","publicacion":"Pulsera","grupo":"en_curso","estado":"entregado",
            "precio_centavos":25000,"comision_centavos":2000,"fecha":"2026-11-02T15:00:00+00:00","pagado_en":"2026-11-02T15:00:00+00:00",
            "retenido_hasta":"2026-11-04T15:00:00+00:00","liberado_en":null,
            "reembolso":{"estado":"solicitado","en_curso":true,"causa":null,"solicitado_en":"2026-11-03T15:00:00+00:00","resuelto_en":null}}],
            "hay_mas":true}"""
        val r = Gson().fromJson(json, MisVentasResponse::class.java)
        assertEquals(6, r.resumen.total)
        assertEquals(4, r.resumen.concluidas)
        assertTrue(r.hayMas)
        val v = r.ventas.single()
        assertEquals("abc", v.pedidoId)
        assertEquals("reto", v.tipo)
        assertEquals(25000, v.precioCentavos)
        assertEquals("solicitado", v.reembolso?.estado)
        assertTrue(v.reembolso?.enCurso == true)
        assertNull(v.liberadoEn)
    }

    @Test
    fun unaRespuestaVaciaNoRompeNada() {
        val r = Gson().fromJson("""{"resumen":{"total":0},"ventas":[],"hay_mas":false}""", MisVentasResponse::class.java)
        assertTrue(r.ventas.isEmpty())
        assertEquals(0, r.resumen.enCurso)
        assertFalse(r.hayMas)
    }

    // ---- filtros

    @Test
    fun cadaFiltroManda_SuClaveAlServidor() {
        assertEquals(
            listOf(null, "en_curso", "concluidas", "reembolsadas", "por_pagar", "sin_efecto"),
            GrupoVenta.values().map { it.clave }
        )
    }

    @Test
    fun losFiltrosDicenCuantasVentasTienen() {
        val r = ResumenVentas(porPagar = 1, enCurso = 2, concluidas = 3, reembolsadas = 4, sinEfecto = 5, total = 15)
        assertEquals(15, cuantasEnGrupo(r, GrupoVenta.TODAS))
        assertEquals("En curso (2)", etiquetaFiltroVenta(r, GrupoVenta.EN_CURSO))
        assertEquals("Sin efecto (5)", etiquetaFiltroVenta(r, GrupoVenta.SIN_EFECTO))
        assertEquals("Todas", etiquetaFiltroVenta(null, GrupoVenta.TODAS))   // mientras carga
    }

    @Test
    fun losTextosDeTotalYDeVacio() {
        assertEquals("Todavía no tienes ventas.", textoTotalVentas(ResumenVentas()))
        assertEquals("Tienes 1 venta.", textoTotalVentas(ResumenVentas(total = 1)))
        assertEquals("Tienes 6 ventas.", textoTotalVentas(ResumenVentas(total = 6)))
        assertTrue(textoSinVentas(GrupoVenta.TODAS).startsWith("Aún no tienes ventas"))
        assertEquals("No hay ventas en «Concluidas».", textoSinVentas(GrupoVenta.CONCLUIDAS))
    }

    // ---- etiquetas y explicaciones

    @Test
    fun cadaGrupoTieneSuEtiqueta() {
        assertEquals("Por pagar", etiquetaEstadoVenta(venta("por_pagar", "pendiente")))
        assertEquals("En curso", etiquetaEstadoVenta(venta("en_curso", "entregado")))
        assertEquals("Concluida", etiquetaEstadoVenta(venta("concluidas", "completado")))
        assertEquals("Reembolsada", etiquetaEstadoVenta(venta("reembolsadas", "reembolsado")))
        assertEquals("Cancelada", etiquetaEstadoVenta(venta("sin_efecto", "cancelado")))
        assertEquals("Vencida", etiquetaEstadoVenta(venta("sin_efecto", "vencido")))
        assertEquals("Con error de pago", etiquetaEstadoVenta(venta("sin_efecto", "fallido")))
    }

    @Test
    fun unReembolsoEnCursoMandaSobreElEstadoDelPedido() {
        val v = venta("en_curso", "entregado", ReembolsoDeVenta(estado = "solicitado", enCurso = true))
        assertEquals("Reembolso en curso", etiquetaEstadoVenta(v))
        assertTrue(explicacionDeVenta(v).contains("no se te transfiere"))
    }

    @Test
    fun unReembolsoRechazadoNoCambiaLaEtiqueta() {
        val v = venta("en_curso", "entregado", ReembolsoDeVenta(estado = "rechazado", enCurso = false))
        assertEquals("En curso", etiquetaEstadoVenta(v))
    }

    @Test
    fun laReembolsadaDiceCuantoSeLeDescuenta() {
        val v = venta("reembolsadas", "reembolsado", ReembolsoDeVenta(estado = "reembolsado"))
        assertTrue(explicacionDeVenta(v, 1272).contains("\$12.72"))
        assertTrue(explicacionDeVenta(v, 0).contains("No se te descuenta nada"))
        assertTrue(explicacionDeVenta(v, null).contains("No se te descuenta nada"))
    }

    @Test
    fun unaVentaEnCursoDiceCuandoSeLeTransfiere() {
        val con = venta("en_curso", "entregado", retenidoHasta = "2026-11-04T15:00:00+00:00")
        assertTrue(explicacionDeVenta(con).contains("a partir del"))
        assertEquals("Ya se pagó. Todavía no se te transfiere.", explicacionDeVenta(venta("en_curso", "entregado")))
    }

    @Test
    fun unaConcluidaDiceQueYaSeLeTransfirio() {
        assertTrue(explicacionDeVenta(venta("concluidas", "completado", liberadoEn = "2026-11-06T15:00:00+00:00")).startsWith("Pago transferido a ti el"))
        assertEquals("Pago transferido a ti.", explicacionDeVenta(venta("concluidas", "completado")))
    }

    @Test
    fun lasSinEfectoExplicanPorQue() {
        assertTrue(explicacionDeVenta(venta("sin_efecto", "cancelado")).contains("canceló"))
        assertTrue(explicacionDeVenta(venta("sin_efecto", "vencido")).contains("Venció"))
        assertTrue(explicacionDeVenta(venta("sin_efecto", "fallido")).contains("no se pudo completar"))
    }

    @Test
    fun laFraseParaTalkBackTrae_NombreMontoYEstado() {
        val frase = resumenVentaParaVoz(venta("en_curso", "entregado"))
        assertTrue(frase.startsWith("Pulsera, 250 pesos, En curso."))
    }

    @Test
    fun sinPrecioNoSeInventaUnMonto() {
        assertFalse(resumenVentaParaVoz(venta("por_pagar", "pendiente", precio = null)).contains("pesos"))
    }
}