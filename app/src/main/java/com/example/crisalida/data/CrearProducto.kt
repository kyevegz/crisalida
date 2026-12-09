package com.example.crisalida.data

/* ================================================================
 * Botón «Crear producto» del Marketplace (issue 15.3b), sin nada de Android para poder probarlo.
 * Mismas reglas que la ruta «publicar_producto» y la orden de voz «publicar producto»: solo vendedoras,
 * y nunca en modo camuflaje. La compradora no ve el botón.
 * ================================================================ */

/** Ruta que abre el botón: la misma que ya usan Perfil, Portafolio, Inicio y la orden de voz. */
const val RUTA_CREAR_PRODUCTO = "publicar_producto"

fun puedeCrearProducto(esCompradora: Boolean, esCamuflaje: Boolean): Boolean = !esCompradora && !esCamuflaje