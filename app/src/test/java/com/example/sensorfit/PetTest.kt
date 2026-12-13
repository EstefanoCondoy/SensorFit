package com.example.sensorfit

import org.junit.Assert.*
import org.junit.Test

class PetTest {
    private val perro = PetStateMachine()
    private val ambiente = DetectorAmbiente()

    @Test
    fun solo_cuenta_flancos_validos() {
        perro.iniciar(0, false)
        assertFalse(perro.mano(true, 1))
        assertFalse(perro.mano(false, 10))
        assertTrue(perro.mano(true, 500))
        repeat(20) { assertFalse(perro.mano(true, 510L + it)) }
        assertEquals(1, perro.caricias)
        assertEquals(Emocion.ACARICIADO, perro.estado(600, false))
        perro.mano(false, 700)
        perro.mano(true, 800)
        assertEquals(Emocion.EMOCIONADO, perro.estado(850, false))
        repeat(20) {
            perro.mano(false, 900L + it * 2)
            perro.mano(true, 901L + it * 2)
        }
        assertEquals(100, perro.felicidad)
        perro.iniciar(2000, false)
        assertFalse(perro.mano(true, 2050))
    }

    @Test
    fun oscuridad_sostenida_y_retorno_al_dia() {
        assertFalse(ambiente.actualizar(3f, false, 0))
        assertFalse(ambiente.actualizar(3f, false, 1100))
        assertTrue(ambiente.actualizar(3f, false, 1300))
        assertTrue(ambiente.actualizar(20f, false, 4000))
        assertTrue(ambiente.actualizar(80f, false, 5000))
        assertFalse(ambiente.actualizar(80f, false, 6500))
        assertFalse(ambiente.actualizar(15f, false, 9500))
    }

    @Test
    fun una_caricia_con_sombra_congela_y_espera() {
        ambiente.actualizar(90f, false, 0)
        ambiente.actualizar(0f, false, 9000)
        for (ms in 9100L..15000L step 100) assertFalse(ambiente.actualizar(0f, true, ms))
        assertFalse(ambiente.actualizar(0f, false, 15100))
        assertFalse(ambiente.actualizar(0f, false, 15800))
        assertFalse(ambiente.actualizar(90f, false, 16000))
        assertFalse(ambiente.actualizar(90f, false, 19000))
    }

    @Test
    fun miedo_calma_sueno_y_atencion() {
        perro.iniciar(0, false)
        perro.mano(false, 0)
        assertEquals(Emocion.NEUTRAL, perro.estado(6000, false))
        assertEquals(Emocion.TRISTE, perro.estado(21000, false))
        assertEquals(Emocion.ASUSTADO, perro.estado(22000, true))
        perro.mano(true, 23000)
        assertEquals(Emocion.ASUSTADO, perro.estado(24000, true))
        assertEquals(Emocion.TRANQUILO, perro.estado(25000, true))
        assertEquals(Emocion.DORMIDO, perro.estado(30000, true))
        perro.mano(false, 31000)
        assertEquals(Emocion.FELIZ, perro.estado(32000, false))
    }

    @Test
    fun ausencia_y_seleccion_exclusiva() {
        assertEquals(Fuente.NINGUNA, Fuente.elegir(false, false))
        assertEquals(Fuente.PROXIMIDAD, Fuente.elegir(true, false, true))
        assertEquals(Fuente.PALMA, Fuente.elegir(false, true))
        assertEquals(Fuente.PROXIMIDAD, Fuente.elegir(true, true))
        assertEquals(Fuente.PALMA, Fuente.elegir(true, true, true))
        assertFalse(ambiente.actualizar(null, false, 5000))
    }
}
