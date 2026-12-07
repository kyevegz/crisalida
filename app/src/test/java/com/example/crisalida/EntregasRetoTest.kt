package com.example.crisalida

import com.example.crisalida.data.ArchivoElegido
import com.example.crisalida.data.EntregaPendiente
import com.example.crisalida.data.EntregaRetoRequest
import com.example.crisalida.data.EntregaVistaDto
import com.example.crisalida.data.ArchivoVistoDto
import com.example.crisalida.data.MAX_ARCHIVO_ENTREGA_BYTES
import com.example.crisalida.data.MAX_TEXTO_ENTREGA
import com.example.crisalida.data.ResultadoApi
import com.example.crisalida.data.VerEntregaResponse
import com.example.crisalida.data.aBase64
import com.example.crisalida.data.cuerpoDeEntrega
import com.example.crisalida.data.entregaPendienteAJson
import com.example.crisalida.data.extensionDe
import com.example.crisalida.data.leerEntregaPendiente
import com.example.crisalida.data.limpiarMensajeEntrega
import com.example.crisalida.data.mensajeDeErrorEntrega
import com.example.crisalida.data.mismaEntrega
import com.example.crisalida.data.problemaConArchivo
import com.example.crisalida.data.puedeEntregar
import com.example.crisalida.data.resumenDeEntrega
import com.example.crisalida.data.textoPeso
import com.google.gson.GsonBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntregasRetoTest {
    private val gson = GsonBuilder().disableHtmlEscaping().create()   // sin esto Gson escribe "=" como \u003d

    @Test fun base64CoincideConElEstandar() {
        assertEquals("", aBase64(ByteArray(0)))
        assertEquals("Zg==", aBase64("f".toByteArray()))
        assertEquals("Zm8=", aBase64("fo".toByteArray()))
        assertEquals("Zm9v", aBase64("foo".toByteArray()))
        assertEquals("Zm9vYg==", aBase64("foob".toByteArray()))
        assertEquals("Zm9vYmE=", aBase64("fooba".toByteArray()))
        assertEquals("Zm9vYmFy", aBase64("foobar".toByteArray()))
        val todos = ByteArray(256) { it.toByte() }
        assertEquals(java.util.Base64.getEncoder().encodeToString(todos), aBase64(todos))      // incluye bytes mayores a 127
    }

    @Test fun elTipoSeRevisaPorLaExtension() {
        assertEquals("xlsx", extensionDe("Tickets.XLSX"))
        assertEquals("", extensionDe("sinextension"))
        for (n in listOf("a.pdf", "a.JPG", "a.jpeg", "a.png", "a.webp", "a.docx", "a.xlsx", "a.csv", "a.txt")) assertNull(n, problemaConArchivo(n, 1000))
        for (n in listOf("virus.exe", "a.apk", "a.html", "a.zip", "a.pdf.exe", "sinextension", "a.doc", "a.xls")) {
            assertTrue(n, problemaConArchivo(n, 1000)!!.contains("no se acepta"))
        }
    }

    @Test fun elPesoMaximoEsDe2Mb() {
        assertNull(problemaConArchivo("a.pdf", MAX_ARCHIVO_ENTREGA_BYTES))
        val aviso = problemaConArchivo("a.pdf", MAX_ARCHIVO_ENTREGA_BYTES + 1)!!
        assertTrue(aviso.contains("máximo es 2 MB"))
        assertTrue(problemaConArchivo("a.pdf", 0)!!.contains("vacío"))
        assertNull(problemaConArchivo("a.pdf", null))              // el teléfono no dijo el peso: se revisa al leerlo
    }

    @Test fun elPesoSeEscribeLegible() {
        assertEquals("500 B", textoPeso(500))
        assertEquals("1 KB", textoPeso(1024))
        assertEquals("850 KB", textoPeso(850 * 1024))
        assertEquals("1.5 MB", textoPeso(1536 * 1024))
        assertEquals("2.0 MB", textoPeso(MAX_ARCHIVO_ENTREGA_BYTES))
    }

    @Test fun paraEntregarHaceFaltaAlgo() {
        val archivo = ArchivoElegido("a.csv", byteArrayOf(1, 2, 3))
        assertFalse(puedeEntregar(null, null))
        assertFalse(puedeEntregar("", null))
        assertFalse(puedeEntregar("   \n ", null))
        assertTrue(puedeEntregar("Listo", null))
        assertTrue(puedeEntregar(null, archivo))
        assertTrue(puedeEntregar("Listo", archivo))
    }

    @Test fun elMensajeSeLimpiaYSeCorta() {
        assertNull(limpiarMensajeEntrega("  "))
        assertNull(limpiarMensajeEntrega(null))
        assertEquals("hola", limpiarMensajeEntrega("  hola \n"))
        assertEquals(MAX_TEXTO_ENTREGA, limpiarMensajeEntrega("a".repeat(5000))?.length)
    }

    @Test fun elCuerpoLlevaSoloLoQueHay() {
        val soloTexto = gson.toJson(cuerpoDeEntrega(" Listo ", null, null))
        assertEquals("{\"texto\":\"Listo\"}", soloTexto)                              // Gson omite lo nulo
        val soloArchivo = gson.toJson(cuerpoDeEntrega("  ", "tickets.csv", "a,b\n".toByteArray()))
        assertEquals("{\"archivo\":{\"nombre\":\"tickets.csv\",\"contenido\":\"YSxiCg==\"}}", soloArchivo)
        val ambos = cuerpoDeEntrega("Hola", "a.pdf", byteArrayOf(0x25, 0x50))
        assertEquals("Hola", ambos.texto)
        assertEquals("a.pdf", ambos.archivo?.nombre)
        assertNull(cuerpoDeEntrega(null, null, null).texto)
        // un nombre sin bytes (o al revés) no manda archivo
        assertNull(cuerpoDeEntrega("x", "a.pdf", null).archivo)
    }

    @Test fun laEntregaEnColaSeGuardaYSeLee() {
        val p = EntregaPendiente("acep-1", "Listo", "tickets.xlsx")
        assertEquals(p, leerEntregaPendiente(entregaPendienteAJson(p)))
        assertEquals(EntregaPendiente("acep-1", null, "a.pdf"), leerEntregaPendiente(entregaPendienteAJson(EntregaPendiente("acep-1", null, "a.pdf"))))
    }

    @Test fun lasEntregasGuardadasPorUnaVersionAnteriorNoSeEnvianSinCuerpo() {
        assertNull(leerEntregaPendiente("0f6a9c1e-1b2d-4c3e-8f40-5a6b7c8d9e01"))     // antes solo se guardaba el id
        assertNull(leerEntregaPendiente("{no es json"))
        assertNull(leerEntregaPendiente("{\"aceptacionId\":\"\",\"texto\":\"x\"}"))
        assertNull(leerEntregaPendiente("{\"aceptacionId\":\"a1\"}"))               // sin texto ni archivo
    }

    @Test fun noSeGuardaDosVecesLaEntregaDeLaMismaAceptacion() {
        val a = entregaPendienteAJson(EntregaPendiente("acep-1", "primera"))
        val b = entregaPendienteAJson(EntregaPendiente("acep-1", "otra", "a.pdf"))
        val c = entregaPendienteAJson(EntregaPendiente("acep-2", "primera"))
        assertTrue(mismaEntrega(a, b))
        assertFalse(mismaEntrega(a, c))
        assertTrue(mismaEntrega("id-viejo", "id-viejo"))
    }

    @Test fun leeLaRespuestaDeVerEntrega() {
        val json = """{"aceptacion_id":"a1","reto":"Pasar tickets a Excel","estado":"aceptado","rechazos":1,"motivo_rechazo":"Faltan los de noviembre",
            "es_mi_entrega":true,"entrega":{"numero":1,"texto":"Listo","archivo":{"nombre":"tickets.xlsx","tipo":"application/vnd.ms-excel","bytes":2048,"ruta":"/retos/aceptaciones/a1/entrega/archivo"},"enviada_en":"2026-12-06T12:00:00+00:00"}}"""
        val d = gson.fromJson(json, VerEntregaResponse::class.java)
        assertEquals("aceptado", d.estado)
        assertEquals(1, d.rechazos)
        assertEquals("Faltan los de noviembre", d.motivoRechazo)
        assertEquals("tickets.xlsx", d.entrega?.archivo?.nombre)
        assertEquals(2048, d.entrega?.archivo?.bytes)
        val vacio = gson.fromJson("""{"aceptacion_id":"a1","estado":"aceptado","entrega":null}""", VerEntregaResponse::class.java)
        assertNull(vacio.entrega)
        assertNull(vacio.motivoRechazo)
    }

    @Test fun elResumenDiceQueLlego() {
        assertEquals("Un mensaje", resumenDeEntrega(EntregaVistaDto(texto = "Hola")))
        assertEquals("Un archivo (a.pdf)", resumenDeEntrega(EntregaVistaDto(archivo = ArchivoVistoDto("a.pdf"))))
        assertEquals("Mensaje y un archivo (a.pdf)", resumenDeEntrega(EntregaVistaDto(texto = "Hola", archivo = ArchivoVistoDto("a.pdf"))))
        assertTrue(resumenDeEntrega(null).contains("Todavía no"))
    }

    @Test fun losErroresDelServidorSeMuestranConSuMotivo() {
        assertEquals("El archivo no parece un .pdf de verdad.", mensajeDeErrorEntrega(ResultadoApi.Error("El archivo no parece un .pdf de verdad.", codigoHttp = 422)))
        assertTrue(mensajeDeErrorEntrega(ResultadoApi.Error("x", codigoHttp = 413)).contains("2 MB"))
        assertTrue(mensajeDeErrorEntrega(ResultadoApi.Error("x", codigoHttp = 404)).contains("ya no está en curso"))
    }

    @Test fun elRequestSeSerializaConLosNombresDelServidor() {
        val json = gson.toJson(EntregaRetoRequest("Hola", null))
        assertTrue(json.contains("\"texto\":\"Hola\""))
    }
}
