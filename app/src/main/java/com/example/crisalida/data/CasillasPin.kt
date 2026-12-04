package com.example.crisalida.data

/*
 * Regla de las casillas del PIN (issue 11.2) sin nada de Android, para probarla con pruebas unitarias.
 */

/**
 * Cuál casilla se marca como activa (con borde) mientras se escribe el PIN: la que sigue por llenar. Si el PIN ya
 * está completo, la última. Devuelve -1 cuando el campo no tiene el foco (ninguna se marca).
 */
fun casillaActivaDelPin(largoEscrito: Int, tieneFoco: Boolean, totalCasillas: Int = 6): Int {
    if (!tieneFoco || totalCasillas <= 0) return -1
    return largoEscrito.coerceIn(0, totalCasillas - 1)
}
