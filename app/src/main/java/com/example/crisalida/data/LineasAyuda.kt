package com.example.crisalida.data

/*
 * Líneas de ayuda (issue 12.1): la lista de teléfonos vive aquí, en un solo lugar, y se usa en Inicio y en
 * «Respirar con Lilu». Sin nada de Android, para probar las reglas con pruebas unitarias.
 */

data class LineaAyuda(val numero: String, val descripcion: String)

val LINEAS_AYUDA = listOf(
    LineaAyuda("9-1-1", "Emergencias en curso"),
    LineaAyuda("0-7-5", "Línea de Atención a las Mujeres"),
    LineaAyuda("473 164 0369", "WhatsApp de Apoyo a Mujeres"),
    LineaAyuda("0-8-9", "Denuncia Anónima"),
    LineaAyuda("800 290 0024", "Línea de salud mental")
)

/** Lo que se le pasa al marcador del teléfono: solo dígitos (y el + si lo hubiera). «0-7-5» → «075». */
fun numeroParaMarcar(numero: String): String = numero.replace(Regex("[^0-9+]"), "")

/**
 * Cómo se lee el número con TalkBack, dígito por dígito, para que no diga «menos» por los guiones ni lo lea como una
 * cantidad: «0-7-5» → «0 7 5»; «473 164 0369» → «4 7 3, 1 6 4, 0 3 6 9».
 */
fun numeroParaLeer(numero: String): String {
    val grupos = numero.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }
    return if (grupos.all { it.length == 1 }) grupos.joinToString(" ")
    else grupos.joinToString(", ") { grupo -> grupo.toList().joinToString(" ") }
}

/** Lo que anuncia TalkBack en el botón: «Llamar: Línea de Atención a las Mujeres, 0 7 5». */
fun descripcionParaLeer(linea: LineaAyuda): String = "Llamar: ${linea.descripcion}, ${numeroParaLeer(linea.numero)}"
