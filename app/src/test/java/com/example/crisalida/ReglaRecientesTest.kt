package com.example.crisalida

import com.example.crisalida.data.debeBloquearCapturas
import com.example.crisalida.data.debeMarcarVentanaSegura
import com.example.crisalida.data.debeOcultarEnRecientes
import com.example.crisalida.data.esRutaSensible
import com.example.crisalida.data.esRutaSiempreSegura
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglaRecientesTest {
    private fun oculta(camuflaje: Boolean = false, siempre: Boolean = false, sensible: Boolean = false, segura: Boolean = false) =
        debeOcultarEnRecientes(camuflaje, siempre, sensible, segura)

    // ---------------------------------------------------------------- recientes

    @Test
    fun enPantallasNormalesLaMiniaturaMuestraElContenido() {
        assertFalse(oculta())
    }

    @Test
    fun enPantallasSensiblesLaMiniaturaSigueEnBlanco() {
        assertTrue(oculta(sensible = true))
        assertTrue(oculta(segura = true))
    }

    @Test
    fun conElInterruptorActivadoSiempreSaleEnBlanco() {
        assertTrue(oculta(siempre = true))
        assertTrue(oculta(siempre = true, sensible = true))
    }

    @Test
    fun enCamuflajeNuncaSeOcultaNada() {
        assertFalse(oculta(camuflaje = true))
        assertFalse(oculta(camuflaje = true, siempre = true))
        assertFalse(oculta(camuflaje = true, sensible = true))
        assertFalse(oculta(camuflaje = true, segura = true))
    }

    // ---------------------------------------------------------------- capturas (igual que antes)

    @Test
    fun lasCapturasSeBloqueanEnPantallasSensiblesSiElInterruptorEstaEncendido() {
        assertTrue(debeBloquearCapturas(false, true, true, false))
        assertFalse(debeBloquearCapturas(false, false, true, false))
        assertFalse(debeBloquearCapturas(false, true, false, false))
    }

    @Test
    fun lasPantallasDeCodigosSiempreBloqueanCapturas() {
        assertTrue(debeBloquearCapturas(false, false, false, true))
        assertTrue(debeBloquearCapturas(false, true, false, true))
    }

    @Test
    fun enCamuflajeNoSeBloqueanCapturas() {
        assertFalse(debeBloquearCapturas(true, true, true, true))
    }

    // ---------------------------------------------------------------- ventana segura

    @Test
    fun enPrimerPlanoEnPantallaNormalLaVentanaNoEsSegura() {
        assertFalse(debeMarcarVentanaSegura(false, true, false, false, false, enSegundoPlano = false))
        assertFalse(debeMarcarVentanaSegura(false, true, true, false, false, enSegundoPlano = false))   // «ocultar en recientes» no afecta en primer plano
    }

    @Test
    fun enSegundoPlanoEnPantallaNormalSoloEsSeguraConElInterruptor() {
        assertFalse(debeMarcarVentanaSegura(false, true, false, false, false, enSegundoPlano = true))
        assertTrue(debeMarcarVentanaSegura(false, true, true, false, false, enSegundoPlano = true))
    }

    @Test
    fun enSegundoPlanoEnPantallaSensibleSiempreEsSegura() {
        assertTrue(debeMarcarVentanaSegura(false, false, false, true, false, enSegundoPlano = true))   // aunque apague el bloqueo de capturas
        assertTrue(debeMarcarVentanaSegura(false, false, false, false, true, enSegundoPlano = true))
    }

    @Test
    fun enPantallaSensibleSinBloqueoDeCapturasEnPrimerPlanoSePuedeCapturar() {
        assertFalse(debeMarcarVentanaSegura(false, false, false, true, false, enSegundoPlano = false))
    }

    @Test
    fun enCamuflajeLaVentanaNuncaEsSegura() {
        assertFalse(debeMarcarVentanaSegura(true, true, true, true, true, enSegundoPlano = true))
    }

    // ---------------------------------------------------------------- rutas

    @Test
    fun lasRutasSensiblesSonLasDelIssue() {
        listOf("bienestar", "bienestar_registros", "perfil", "configuracion").forEach { assertTrue(esRutaSensible(it)) }
        listOf("home", "retos", "marketplace", "publicar_reto", "publicar_producto", "login", null).forEach { assertFalse(esRutaSensible(it)) }
    }

    @Test
    fun elRegistroYLosFormulariosDeDatosPersonalesSonSensibles() {
        listOf(
            "completar_datos",
            "register/{rol}", "register/compradora", "register/vendedora",      // patrón de la navegación y ruta concreta
            "requiere_correo/{destino}", "requiere_correo/publicar_reto"
        ).forEach { assertTrue(esRutaSensible(it)) }
    }

    @Test
    fun rutasParecidasPeroDistintasNoSeConfunden() {
        listOf("registerOtraCosa", "register", "requiere_correo", "elegir_rol", "aviso", "completar_datos_extra").forEach { assertFalse(esRutaSensible(it)) }
    }

    @Test
    fun enElRegistroLaMiniaturaSaleEnBlancoYEnCamuflajeNo() {
        assertTrue(debeOcultarEnRecientes(false, false, esRutaSensible("register/compradora"), false))
        assertFalse(debeOcultarEnRecientes(true, false, esRutaSensible("register/compradora"), false))
    }

    @Test
    fun lasRutasDeCodigosDeRecuperacionSiempreSonSeguras() {
        listOf("codigo_recuperacion", "recuperar_pin_codigo", "recuperar_pin_correo").forEach { assertTrue(esRutaSiempreSegura(it)) }
        assertFalse(esRutaSiempreSegura("perfil"))
        assertFalse(esRutaSiempreSegura(null))
    }

    @Test
    fun laPantallaDeNivelesSeProtegeComoElPerfil() {
        assertTrue(esRutaSensible("como_subo_de_nivel"))
        assertTrue(debeOcultarEnRecientes(false, false, esRutaSensible("como_subo_de_nivel"), false))
        assertTrue(debeBloquearCapturas(false, true, esRutaSensible("como_subo_de_nivel"), false))
        assertFalse(debeOcultarEnRecientes(true, false, esRutaSensible("como_subo_de_nivel"), false))   // en camuflaje no se protege nada
    }

    @Test
    fun lasCategoriasDeConfiguracionSeProtegenComoConfiguracion() {
        listOf("configuracion/seguridad", "configuracion/cuenta", "configuracion/apariencia", "configuracion/ayuda",
            "configuracion/{categoria}").forEach { assertTrue(esRutaSensible(it)) }
        assertTrue(debeOcultarEnRecientes(false, false, esRutaSensible("configuracion/cuenta"), false))
        assertTrue(debeBloquearCapturas(false, true, esRutaSensible("configuracion/cuenta"), false))
        assertFalse(debeBloquearCapturas(true, true, esRutaSensible("configuracion/cuenta"), false))   // camuflaje: nada
        assertFalse(esRutaSensible("configuracionExtra/cuenta"))
    }
}