package com.example.crisalida.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.text.Normalizer

/*
 * Issue 13.12: si lo que alguien quiere publicar como reto ya lo ofrecen otras usuarias como servicio
 * (por ejemplo «busco quien borde 5 playeras»), la app le sugiere verlas antes de publicar.
 *
 * Usa lo que el servidor YA ofrece: GET /marketplace?tipo=servicio&q=<palabra>. Esa búsqueda solo encuentra
 * publicaciones que contengan el texto tal cual, así que NO se manda el título entero (no encontraría nada):
 * se sacan las palabras que importan, se busca cada una por su raíz («borde» → «bord», que también encuentra
 * «bordado») y se juntan los resultados, poniendo primero los que coinciden con más palabras.
 * Es solo una ayuda: si algo falla o no hay nada parecido, no se muestra nada y publicar sigue igual.
 */

const val MAX_PALABRAS_BUSQUEDA = 3
const val MAX_SUGERENCIAS = 3
private const val LARGO_MINIMO_PALABRA = 4
private const val LARGO_MAXIMO_RAIZ = 5
private const val CARACTERES_DE_DESCRIPCION = 200

// palabras que se usan al pedir algo y no dicen qué se pide (sin acentos, en minúsculas)
private val PALABRAS_SIN_VALOR = setOf(
    "busco", "buscando", "buscar", "buscamos", "necesito", "necesitamos", "necesita", "quiero", "queremos", "quisiera",
    "quien", "quienes", "alguien", "alguna", "alguno", "algunas", "algunos", "persona", "personas",
    "para", "como", "pero", "porque", "cuando", "donde", "desde", "hasta", "entre", "sobre", "hacia", "segun",
    "este", "esta", "esto", "estos", "estas", "ese", "esa", "eso", "esos", "esas", "aquel", "aquella",
    "unas", "unos", "algo", "todo", "toda", "todos", "todas", "cada", "otro", "otra", "otros", "otras",
    "hacer", "haga", "hagan", "haces", "puede", "pueda", "puedan", "ayuda", "ayudar", "ayude", "favor", "urge", "urgente",
    "tengo", "tener", "tiene", "tienen", "mucho", "mucha", "muchos", "muchas", "poco", "poca", "muy", "mas", "menos",
    "reto", "retos", "trabajo", "trabajos", "servicio", "servicios", "pago", "pagar", "pagare", "precio", "dias", "dia", "horas", "hora"
)

fun sinAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/** La parte de la palabra que se busca: «borde» → «bord», «playeras» → «playe», «tela» → «tela». Conserva los acentos (la base los distingue). */
fun raizDePalabra(palabra: String): String =
    if (palabra.length <= LARGO_MINIMO_PALABRA) palabra else palabra.take(minOf(LARGO_MAXIMO_RAIZ, palabra.length - 1))

private fun palabrasDe(texto: String): List<String> =
    texto.lowercase()
        .split(Regex("[^\\p{L}]+"))                       // solo letras: los números («5 playeras») no cuentan
        .filter { it.length >= LARGO_MINIMO_PALABRA && sinAcentos(it) !in PALABRAS_SIN_VALOR }

/**
 * Las raíces que se van a buscar (máximo [MAX_PALABRAS_BUSQUEDA]). Se parte del título; las palabras más largas
 * suelen ser las más específicas. Si el título no da ninguna, se intenta con el inicio de la descripción.
 */
fun palabrasClave(titulo: String, descripcion: String = ""): List<String> {
    fun elegir(texto: String) = palabrasDe(texto)
        .map(::raizDePalabra).distinct()
        .sortedByDescending { it.length }                // estable: a igual largo se respeta el orden en que se escribieron
        .take(MAX_PALABRAS_BUSQUEDA)
    return elegir(titulo).ifEmpty { elegir(descripcion.take(CARACTERES_DE_DESCRIPCION)) }
}

/**
 * Junta los resultados de cada palabra: solo servicios, sin repetir y sin las de la propia usuaria; primero los que
 * coinciden con más palabras, luego los más vendidos y mejor calificados. Devuelve como máximo [MAX_SUGERENCIAS].
 */
fun combinarResultados(porPalabra: List<List<PublicacionDto>>): List<PublicacionDto> {
    val aciertos = LinkedHashMap<String, Pair<PublicacionDto, Int>>()
    porPalabra.forEach { lista ->
        lista.filter { it.tipo == "servicio" && !it.esMia }.distinctBy { it.id }.forEach { p ->
            val previo = aciertos[p.id]
            aciertos[p.id] = p to ((previo?.second ?: 0) + 1)
        }
    }
    return aciertos.values
        .sortedWith(
            compareByDescending<Pair<PublicacionDto, Int>> { it.second }
                .thenByDescending { it.first.vendidos }
                .thenByDescending { it.first.calificacion ?: 0.0 }
        )
        .map { it.first }
        .take(MAX_SUGERENCIAS)
}

fun precioDeSugerencia(p: PublicacionDto): String = formatearPesos(Math.round(p.precio * 100.0).toInt()) + " MXN"

/** Lo que TalkBack lee al tocar una sugerencia: qué es, de quién y cuánto cuesta. */
fun descripcionDeSugerencia(p: PublicacionDto): String {
    val quien = p.vendedora?.takeIf { it.isNotBlank() }?.let { ", de $it" }.orEmpty()
    return "Ver el servicio ${p.titulo}$quien. Desde ${pesosParaVoz(Math.round(p.precio * 100.0).toInt())}"
}

object ServiciosParecidosRepositorio {
    /** Busca cada raíz en paralelo. Si alguna búsqueda falla se ignora; si todas fallan, la lista queda vacía. */
    suspend fun buscar(titulo: String, descripcion: String = ""): List<PublicacionDto> {
        val palabras = palabrasClave(titulo, descripcion)
        if (palabras.isEmpty()) return emptyList()
        val resultados = coroutineScope {
            palabras.map { palabra ->
                async {
                    when (val r = MarketplaceRepositorio.catalogo(tipo = "servicio", busqueda = palabra)) {
                        is ResultadoApi.Exito -> r.datos.publicaciones
                        is ResultadoApi.Error -> emptyList()
                    }
                }
            }.awaitAll()
        }
        return combinarResultados(resultados)
    }
}
