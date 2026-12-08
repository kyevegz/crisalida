package com.example.crisalida

import com.example.crisalida.data.DesgloseResponse
import com.example.crisalida.data.formatearPesos
import com.example.crisalida.data.pesosParaVoz
import com.example.crisalida.data.textoPorcentaje
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue 13.14b: el desglose (precio, comisión y total) lo calcula el SERVIDOR; la app solo lo lee y lo escribe.
 * Estas pruebas fijan el ejemplo de docs/reglas-de-pagos.md ($250 + 8 % = $270) y que la app no cambie los montos.
 */
class DesgloseTest {

    private val json = """
        {"publicacion_id":"p1","moneda":"MXN","precio_centavos":25000,"comision_centavos":2000,
         "comision_porcentaje":8.0,"total_centavos":27000,"metodos":["tarjeta","oxxo","transferencia"]}
    """.trimIndent()

    private val d = Gson().fromJson(json, DesgloseResponse::class.java)

    @Test fun laAppLeeElDesgloseConLosNombresDelServidor() {
        assertEquals(25000, d.precioCentavos)
        assertEquals(2000, d.comisionCentavos)
        assertEquals(27000, d.totalCentavos)
        assertEquals(8.0, d.comisionPorcentaje, 0.0)
        assertEquals("MXN", d.moneda)
        assertEquals(listOf("tarjeta", "oxxo", "transferencia"), d.metodos)
    }

    @Test fun elPrecioMasLaComisionDanElTotal() {
        assertEquals(d.totalCentavos, d.precioCentavos + d.comisionCentavos)
    }

    @Test fun elEjemploDeLasReglasSeEscribeComoSeDocumenta() {
        assertEquals("$250.00", formatearPesos(d.precioCentavos))
        assertEquals("$20.00", formatearPesos(d.comisionCentavos))
        assertEquals("$270.00", formatearPesos(d.totalCentavos))
        assertEquals("8 %", textoPorcentaje(d.comisionPorcentaje))
    }

    @Test fun elDesglosePuedeLeerseConTalkBack() {
        assertEquals("250 pesos", pesosParaVoz(d.precioCentavos))
        assertEquals("20 pesos", pesosParaVoz(d.comisionCentavos))
        assertEquals("270 pesos", pesosParaVoz(d.totalCentavos))
    }

    @Test fun unaRespuestaIncompletaNoRompeNiInventaMontos() {
        val vacio = Gson().fromJson("{}", DesgloseResponse::class.java)
        assertEquals(0, vacio.totalCentavos)
        assertTrue(vacio.metodos.isEmpty())
    }

    @Test fun unaComisionConCentavosSeMuestraExacta() {
        // $199.99 + 8 % = $15.9992 → el servidor redondea a $16.00; la app solo muestra lo que recibe
        val r = Gson().fromJson(
            """{"precio_centavos":19999,"comision_centavos":1600,"comision_porcentaje":8.0,"total_centavos":21599}""",
            DesgloseResponse::class.java
        )
        assertEquals("$199.99", formatearPesos(r.precioCentavos))
        assertEquals("$16.00", formatearPesos(r.comisionCentavos))
        assertEquals("$215.99", formatearPesos(r.totalCentavos))
    }
}
