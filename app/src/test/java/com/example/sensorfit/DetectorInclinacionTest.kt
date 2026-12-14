package com.example.sensorfit

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorInclinacionTest {
    private val detector = DetectorInclinacion()
    private var tiempoNs = 0L

    @Test
    fun calibra_en_vertical_y_distingue_ambos_lados() {
        inclinar(3.0, 45)
        assertTrue(detector.calibrado)
        assertEquals(0, detector.carril)

        inclinar(20.0)
        assertEquals(1, detector.carril)
        assertEquals(17f, detector.grados, 0.1f)

        inclinar(9.0)
        assertEquals(1, detector.carril)
        inclinar(3.0)
        assertEquals(0, detector.carril)
        inclinar(-15.0)
        assertEquals(-1, detector.carril)
    }

    @Test
    fun no_calibra_si_esta_acostado_y_recalibra_tras_una_interrupcion() {
        repeat(60) { medir(0f, 0f, 9.81f) }
        assertFalse(detector.calibrado)

        inclinar(0.0, 45)
        assertTrue(detector.calibrado)
        inclinar(20.0)
        assertEquals(1, detector.carril)

        tiempoNs += 400_000_000L
        inclinar(0.0, 1)
        assertFalse(detector.calibrado)
        assertEquals(0, detector.carril)
    }

    @Test
    fun una_sacudida_fuerte_no_se_interpreta_como_inclinacion() {
        inclinar(0.0, 45)
        repeat(10) { medir(-20f, 9.81f, 0f) }
        assertTrue(detector.calibrado)
        assertEquals(0, detector.carril)
    }

    private fun inclinar(grados: Double, muestras: Int = 40) {
        val radianes = Math.toRadians(grados)
        val x = (-sin(radianes) * 9.81).toFloat()
        val y = (cos(radianes) * 9.81).toFloat()
        repeat(muestras) { medir(x, y, 0f) }
    }

    private fun medir(x: Float, y: Float, z: Float) {
        tiempoNs += 20_000_000L
        detector.muestra(x, y, z, tiempoNs)
    }
}
