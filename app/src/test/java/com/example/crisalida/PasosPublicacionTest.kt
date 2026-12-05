package com.example.crisalida

import com.example.crisalida.data.DatosPublicacion
import com.example.crisalida.data.TIPO_PRODUCTO
import com.example.crisalida.data.TIPO_SERVICIO
import com.example.crisalida.data.TOTAL_PASOS_PUBLICACION
import com.example.crisalida.data.erroresDelPasoPublicacion
import com.example.crisalida.data.hayContenidoParaBorradorPublicacion
import com.example.crisalida.data.nombreDelPasoPublicacion
import com.example.crisalida.data.nombreEsquemaCobro
import com.example.crisalida.data.nombreOpcionEntrega
import com.example.crisalida.data.numeroDeTexto
import com.example.crisalida.data.pasoAnteriorPublicacion
import com.example.crisalida.data.pasoSiguientePublicacion
import com.example.crisalida.data.pasoValidoPublicacion
import com.example.crisalida.data.primerPasoConErroresPublicacion
import com.example.crisalida.data.puedeAvanzarPublicacion
import com.example.crisalida.data.textoIndicadorPasoPublicacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasosPublicacionTest {
    private val paso1 = DatosPublicacion(categoria = "Alimentos", titulo = "Mermelada artesanal")
    private val completo = paso1.copy(precio = "85.50")

    private fun e(paso: Int, d: DatosPublicacion) = erroresDelPasoPublicacion(paso, d)

    // ---------------------------------------------------------------- paso 1

    @Test
    fun elPaso1VacioPideTituloYCategoria() {
        assertEquals(listOf("titulo", "categoria"), e(1, DatosPublicacion()).keys.toList())
    }

    @Test
    fun elPaso1CompletoNoNecesitaDescripcionNiFotos() {
        assertTrue(e(1, paso1).isEmpty())   // la descripción y las fotos siguen siendo opcionales, como hoy
    }

    @Test
    fun elTituloNecesitaAlMenosTresCaracteresSinContarEspaciosDeLosLados() {
        assertEquals("Escribe el título de tu publicación: mínimo 3 caracteres.", e(1, paso1.copy(titulo = "   ")).get("titulo"))
        assertEquals("Al título le faltan 2 caracteres (mínimo 3).", e(1, paso1.copy(titulo = " a ")).get("titulo"))
        assertEquals("Al título le falta 1 carácter (mínimo 3).", e(1, paso1.copy(titulo = "ab")).get("titulo"))
        assertTrue(e(1, paso1.copy(titulo = "abc")).isEmpty())
    }

    @Test
    fun elTituloNoPuedePasarDe120() {
        assertTrue(e(1, paso1.copy(titulo = "a".repeat(120))).isEmpty())
        assertEquals("El título puede tener hasta 120 caracteres: quita 1.", e(1, paso1.copy(titulo = "a".repeat(121))).get("titulo"))
    }

    @Test
    fun laCategoriaEsObligatoria() {
        assertEquals("Elige una categoría.", e(1, paso1.copy(categoria = null)).get("categoria"))
        assertEquals("Elige una categoría.", e(1, paso1.copy(categoria = "  ")).get("categoria"))
    }

    @Test
    fun laDescripcionNoPuedePasarDe1000() {
        assertTrue(e(1, paso1.copy(descripcion = "a".repeat(1000))).isEmpty())
        assertEquals(
            "La descripción puede tener hasta 1000 caracteres: quita 5.",
            e(1, paso1.copy(descripcion = "a".repeat(1005))).get("descripcion")
        )
    }

    // ---------------------------------------------------------------- paso 2

    @Test
    fun elPaso2VacioPideElPrecio() {
        assertEquals(listOf("precio"), e(2, DatosPublicacion()).keys.toList())
        assertEquals("Escribe el precio final de tu publicación.", e(2, DatosPublicacion()).get("precio"))
    }

    @Test
    fun elPrecioDebeSerMayorACeroYHastaCienMil() {
        assertEquals("El precio debe ser mayor a cero.", e(2, completo.copy(precio = "0")).get("precio"))
        assertEquals("El precio debe ser mayor a cero.", e(2, completo.copy(precio = "0.00")).get("precio"))
        assertEquals("El precio no puede pasar de \$100,000 MXN.", e(2, completo.copy(precio = "100000.01")).get("precio"))
        assertTrue(e(2, completo.copy(precio = "0.01")).isEmpty())
        assertTrue(e(2, completo.copy(precio = "100000")).isEmpty())
    }

    @Test
    fun elPrecioAceptaPuntoComaYDosDecimales() {
        assertTrue(e(2, completo.copy(precio = "85,50")).isEmpty())
        assertTrue(e(2, completo.copy(precio = "85.")).isEmpty())
        assertEquals("El precio puede tener hasta 2 decimales.", e(2, completo.copy(precio = "85.555")).get("precio"))
    }

    @Test
    fun elPrecioRechazaLetrasYSignos() {
        val mensaje = "Escribe el precio solo con números, por ejemplo 150 o 150.50."
        assertEquals(mensaje, e(2, completo.copy(precio = "abc")).get("precio"))
        assertEquals(mensaje, e(2, completo.copy(precio = "-5")).get("precio"))
        assertEquals(mensaje, e(2, completo.copy(precio = "1e3")).get("precio"))
        assertEquals(mensaje, e(2, completo.copy(precio = ".")).get("precio"))
        assertEquals(mensaje, e(2, completo.copy(precio = "1.2.3")).get("precio"))
    }

    @Test
    fun losInsumosYLasHorasSonOpcionalesPeroSiSeEscribenDebenSerValidos() {
        assertTrue(e(2, completo.copy(costoInsumos = "", horas = "")).isEmpty())
        assertTrue(e(2, completo.copy(costoInsumos = "0", horas = "0")).isEmpty())
        assertTrue(e(2, completo.copy(costoInsumos = "120.50", horas = "1.5")).isEmpty())
        assertEquals("Escribe los insumos solo con números, por ejemplo 120 o 120.50.", e(2, completo.copy(costoInsumos = "mucho")).get("insumos"))
        assertEquals("Los insumos no pueden pasar de \$100,000.", e(2, completo.copy(costoInsumos = "100001")).get("insumos"))
        assertEquals("Los insumos pueden tener hasta 2 decimales.", e(2, completo.copy(costoInsumos = "1.234")).get("insumos"))
        assertEquals("Escribe las horas solo con números, por ejemplo 1.5.", e(2, completo.copy(horas = "x")).get("horas"))
        assertEquals("Las horas no pueden pasar de 999.", e(2, completo.copy(horas = "1000")).get("horas"))
        assertEquals("Las horas pueden tener hasta 2 decimales.", e(2, completo.copy(horas = "1.555")).get("horas"))
    }

    @Test
    fun numeroDeTextoEntiendePuntoYComa() {
        assertEquals(1.5, numeroDeTexto("1,5")!!, 0.0)
        assertEquals(150.0, numeroDeTexto(" 150. ")!!, 0.0)
        assertEquals(0.5, numeroDeTexto(".5")!!, 0.0)
        assertNull(numeroDeTexto(""))
        assertNull(numeroDeTexto("NaN"))
        assertNull(numeroDeTexto("Infinity"))
    }

    // ---------------------------------------------------------------- paso 3

    @Test
    fun elPaso3EsOpcionalPeroRevisaLosLargos() {
        assertTrue(e(3, completo).isEmpty())
        assertTrue(e(3, completo.copy(zona = "a".repeat(80), puntoEntrega = "b".repeat(200))).isEmpty())
        assertEquals("La zona pública puede tener hasta 80 caracteres.", e(3, completo.copy(zona = "a".repeat(81))).get("zona"))
        assertEquals("La dirección puede tener hasta 200 caracteres.", e(3, completo.copy(puntoEntrega = "b".repeat(201))).get("punto"))
    }

    // ---------------------------------------------------------------- paso 4 y avance

    @Test
    fun elPaso4RevisaTodoLoDeLosPasosAnteriores() {
        assertEquals(listOf("titulo", "categoria", "precio"), e(4, DatosPublicacion()).keys.toList())
        assertTrue(e(4, completo).isEmpty())
    }

    @Test
    fun siguienteSoloSeHabilitaConElPasoCompleto() {
        assertFalse(puedeAvanzarPublicacion(1, DatosPublicacion()))
        assertTrue(puedeAvanzarPublicacion(1, paso1))
        assertFalse(puedeAvanzarPublicacion(2, paso1))
        assertTrue(puedeAvanzarPublicacion(2, completo))
        assertTrue(puedeAvanzarPublicacion(3, completo))
    }

    @Test
    fun enElUltimoPasoYaNoHayMasPasosParaAvanzar() {
        assertFalse(puedeAvanzarPublicacion(TOTAL_PASOS_PUBLICACION, completo))
    }

    @Test
    fun alPublicarSeVuelveAlPrimerPasoConProblemas() {
        assertNull(primerPasoConErroresPublicacion(completo))
        assertEquals(1, primerPasoConErroresPublicacion(completo.copy(titulo = "")))
        assertEquals(2, primerPasoConErroresPublicacion(completo.copy(precio = "")))
        assertEquals(3, primerPasoConErroresPublicacion(completo.copy(zona = "a".repeat(90))))
        assertEquals(1, primerPasoConErroresPublicacion(DatosPublicacion()))
    }

    // ---------------------------------------------------------------- navegación y textos

    @Test
    fun losPasosNuncaSalenDelRango() {
        assertEquals(2, pasoSiguientePublicacion(1))
        assertEquals(4, pasoSiguientePublicacion(4))
        assertEquals(1, pasoAnteriorPublicacion(1))
        assertEquals(3, pasoAnteriorPublicacion(4))
        assertEquals(1, pasoValidoPublicacion(0))
        assertEquals(4, pasoValidoPublicacion(9))
        assertEquals(3, pasoValidoPublicacion(3))
    }

    @Test
    fun elIndicadorYLosNombresDelPaso() {
        assertEquals("Paso 1 de 4", textoIndicadorPasoPublicacion(1))
        assertEquals("Paso 4 de 4", textoIndicadorPasoPublicacion(4))
        assertEquals("Qué ofreces", nombreDelPasoPublicacion(1, TIPO_PRODUCTO))
        assertEquals("Precio", nombreDelPasoPublicacion(2, TIPO_SERVICIO))
        assertEquals("Entrega y zona", nombreDelPasoPublicacion(3, TIPO_PRODUCTO))
        assertEquals("Modalidad y zona", nombreDelPasoPublicacion(3, TIPO_SERVICIO))
        assertEquals("Revisa y publica", nombreDelPasoPublicacion(4, TIPO_PRODUCTO))
    }

    @Test
    fun losTextosDeEntregaSiguenElTipo() {
        assertEquals("Recoger en domicilio", nombreOpcionEntrega(TIPO_PRODUCTO, 1, 2))
        assertEquals("Guía ciega prepago (paquetería)", nombreOpcionEntrega(TIPO_PRODUCTO, 2, 1))
        assertEquals("Bajo encargo previo (tiempo artesanal)", nombreOpcionEntrega(TIPO_PRODUCTO, 3, 1))
        assertEquals("Atención en casa de la vendedora", nombreOpcionEntrega(TIPO_SERVICIO, 3, 1))
        assertEquals("Servicio a domicilio de la compradora", nombreOpcionEntrega(TIPO_SERVICIO, 1, 2))
        assertEquals("Por hora", nombreEsquemaCobro(1))
        assertEquals("Servicio fijo", nombreEsquemaCobro(2))
        assertEquals("Por diseño", nombreEsquemaCobro(3))
    }

    // ---------------------------------------------------------------- borrador

    @Test
    fun soloSeGuardaBorradorSiHayAlgoEscrito() {
        assertFalse(hayContenidoParaBorradorPublicacion(DatosPublicacion()))
        assertFalse(hayContenidoParaBorradorPublicacion(DatosPublicacion(titulo = "  ", categoria = "Alimentos")))
        assertTrue(hayContenidoParaBorradorPublicacion(DatosPublicacion(titulo = "Hola")))
        assertTrue(hayContenidoParaBorradorPublicacion(DatosPublicacion(descripcion = "algo")))
        assertTrue(hayContenidoParaBorradorPublicacion(DatosPublicacion(precio = "50")))
    }
}
