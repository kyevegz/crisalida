package com.example.crisalida

import com.example.crisalida.data.RUTA_CREAR_PRODUCTO
import com.example.crisalida.data.puedeCrearProducto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Botón «Crear producto» del Marketplace (issue 15.3b). */
class CrearProductoTest {
    @Test
    fun laVendedoraVeElBoton() {
        assertTrue(puedeCrearProducto(esCompradora = false, esCamuflaje = false))
    }

    @Test
    fun laCompradoraNoLoVe() {
        assertFalse(puedeCrearProducto(esCompradora = true, esCamuflaje = false))
    }

    @Test
    fun enCamuflajeNadieLoVe() {
        assertFalse(puedeCrearProducto(esCompradora = false, esCamuflaje = true))
        assertFalse(puedeCrearProducto(esCompradora = true, esCamuflaje = true))
    }

    @Test
    fun abreLaMismaPantallaQueLaOrdenDeVoz() {
        // la orden «publicar producto» y los demás botones abren esta ruta: no se crea otra
        assertEquals("publicar_producto", RUTA_CREAR_PRODUCTO)
    }
}