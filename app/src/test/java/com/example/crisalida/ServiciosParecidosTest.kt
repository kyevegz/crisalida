package com.example.crisalida

import com.example.crisalida.data.MAX_PALABRAS_BUSQUEDA
import com.example.crisalida.data.MAX_SUGERENCIAS
import com.example.crisalida.data.PublicacionDto
import com.example.crisalida.data.combinarResultados
import com.example.crisalida.data.descripcionDeSugerencia
import com.example.crisalida.data.etiquetaDeTipo
import com.example.crisalida.data.palabrasClave
import com.example.crisalida.data.precioDeSugerencia
import com.example.crisalida.data.raizDePalabra
import com.example.crisalida.data.sinAcentos
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue 13.12: sugerir servicios y productos parecidos al publicar un reto. Aquí solo se prueba la lógica (qué palabras
 * se buscan y cómo se juntan los resultados); la búsqueda en sí es la que el servidor ya tiene: GET /marketplace?q=.
 */
class ServiciosParecidosTest {

    private fun pub(
        id: String, tipo: String = "servicio", titulo: String = "Bordado", vendedora: String? = "ana",
        precio: Double = 150.0, vendidos: Int = 0, calificacion: Double? = null, esMia: Boolean = false
    ): PublicacionDto = Gson().fromJson(
        """{"id":"$id","tipo":"$tipo","titulo":"$titulo","descripcion":"","precio":$precio,"categoria_id":1,"categoria":"Costura",
            "vendedora":${if (vendedora == null) "null" else "\"$vendedora\""},"es_mia":$esMia,"vendidos":$vendidos,
            "calificacion":${calificacion ?: "null"},"por_encargo":false,"imagenes":[]}""",
        PublicacionDto::class.java
    )

    // ---------- qué se busca

    @Test fun lasRaicesSeBuscanSinLasPalabrasDePedir() {
        // «busco quien» no dicen qué se pide; «5» no es una palabra; «borde» y «playeras» sí
        assertEquals(listOf("playe", "bord"), palabrasClave("Busco quien borde 5 playeras"))
    }

    @Test fun laRaizEncuentraTambienLasOtrasFormasDeLaPalabra() {
        assertEquals("bord", raizDePalabra("borde"))      // encuentra «bordado»
        assertEquals("borda", raizDePalabra("bordado"))
        assertEquals("playe", raizDePalabra("playeras"))  // encuentra «playera»
        assertEquals("costu", raizDePalabra("costura"))
        assertEquals("tela", raizDePalabra("tela"))       // las cortas se buscan completas
    }

    @Test fun laRaizConservaLosAcentosPorqueLaBaseLosDistingue() {
        assertEquals("diseñ", raizDePalabra("diseñar"))
        assertEquals("panad", raizDePalabra("panadería"))
        assertEquals("disenar", sinAcentos("diseñar"))
    }

    @Test fun nuncaSeBuscanMasDeTresPalabras() {
        val r = palabrasClave("Diseñar logotipos creativos modernos para panadería")
        assertEquals(MAX_PALABRAS_BUSQUEDA, r.size)
        assertEquals(listOf("diseñ", "logot", "creat"), r)
    }

    @Test fun lasPalabrasDeLaMismaFamiliaSeBuscanUnaSolaVez() {
        assertEquals(listOf("borda"), palabrasClave("Bordar bordado bordados"))
    }

    @Test fun siElTituloNoDicenadaSeUsaLaDescripcion() {
        assertEquals(listOf("borde", "playe"), palabrasClave("Ayuda urgente", "Necesito que me borden unas playeras"))
    }

    @Test fun sinPalabrasUtilesNoSeBuscaNada() {
        assertTrue(palabrasClave("", "").isEmpty())
        assertTrue(palabrasClave("Necesito ayuda urgente", "para 12 de 5").isEmpty())
    }

    @Test fun lasMayusculasYLosSignosNoEstorban() {
        assertEquals(listOf("playe", "bord"), palabrasClave("¡BUSCO quien BORDE... playeras!!"))
    }

    // ---------- cómo se juntan los resultados

    @Test fun seSugierenServiciosYProductos() {
        val r = combinarResultados(listOf(listOf(pub("1", tipo = "producto"), pub("2"))))
        assertEquals(setOf("1", "2"), r.map { it.id }.toSet())
    }

    @Test fun aIgualCoincidenElServicioVaAntesQueElProducto() {
        val r = combinarResultados(listOf(listOf(pub("prod", tipo = "producto", vendidos = 20), pub("serv", vendidos = 0))))
        assertEquals(listOf("serv", "prod"), r.map { it.id })
    }

    @Test fun cadaSugerenciaDiceSiEsServicioOProducto() {
        assertEquals("Servicio", etiquetaDeTipo(pub("1")))
        assertEquals("Producto", etiquetaDeTipo(pub("2", tipo = "producto")))
    }

    @Test fun nuncaSeSugiereUnaPublicacionDeLaPropiaUsuaria() {
        val r = combinarResultados(listOf(listOf(pub("1", esMia = true), pub("2"))))
        assertEquals(listOf("2"), r.map { it.id })
    }

    @Test fun primeroVanLosQueCoincidenConMasPalabras() {
        val soloUna = pub("a", vendidos = 50)
        val dos = pub("b")
        val r = combinarResultados(listOf(listOf(soloUna, dos), listOf(dos)))
        assertEquals(listOf("b", "a"), r.map { it.id })
    }

    @Test fun conIgualCoincidenciaGananLosMasVendidosYMejorCalificados() {
        val r = combinarResultados(listOf(listOf(
            pub("poco", vendidos = 1), pub("mucho", vendidos = 9), pub("empata1", vendidos = 1, calificacion = 4.8)
        )))
        assertEquals(listOf("mucho", "empata1", "poco"), r.map { it.id })
    }

    @Test fun unMismoServicioNoSeRepite() {
        val r = combinarResultados(listOf(listOf(pub("1"), pub("1")), listOf(pub("1"))))
        assertEquals(1, r.size)
    }

    @Test fun sonComoMuchoTresSugerencias() {
        val r = combinarResultados(listOf((1..8).map { pub("s$it") }))
        assertEquals(MAX_SUGERENCIAS, r.size)
    }

    @Test fun sinResultadosNoHayNada() {
        assertTrue(combinarResultados(emptyList()).isEmpty())
        assertTrue(combinarResultados(listOf(emptyList(), emptyList())).isEmpty())
    }

    // ---------- lo que se escribe y lo que lee TalkBack

    @Test fun elPrecioSeEscribeEnPesos() {
        assertEquals("$150.00 MXN", precioDeSugerencia(pub("1", precio = 150.0)))
        assertEquals("$99.99 MXN", precioDeSugerencia(pub("1", precio = 99.99)))
    }

    @Test fun talkBackLeeQueEsDeQuienYCuanto() {
        assertEquals(
            "Ver el servicio Bordado de playeras, de carmina7. Desde 150 pesos",
            descripcionDeSugerencia(pub("1", titulo = "Bordado de playeras", vendedora = "carmina7", precio = 150.0))
        )
    }

    @Test fun talkBackDiceQueEsUnProductoYSuPrecio() {
        assertEquals(
            "Ver el producto Bordado en playeras, de carmina7. Cuesta 250 pesos",
            descripcionDeSugerencia(pub("1", tipo = "producto", titulo = "Bordado en playeras", vendedora = "carmina7", precio = 250.0))
        )
    }

    @Test fun sinSeudonimoNoSeInventaQuienEs() {
        assertEquals("Ver el servicio Bordado. Desde 150 pesos", descripcionDeSugerencia(pub("1", vendedora = null)))
    }
}
