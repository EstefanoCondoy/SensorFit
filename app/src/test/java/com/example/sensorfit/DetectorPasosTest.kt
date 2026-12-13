package com.example.sensorfit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorPasosTest {
    private val detector = DetectorPasos()
    private var instanteAnterior = 0L
    private var valorAnterior = 9.81f

    @Test
    fun la_gravedad_en_reposo_no_suma_pasos() {
        val total = (0L..100L).count { muestra(9.81f, it * 20) }
        assertEquals(0, total)
    }

    @Test
    fun el_mismo_pico_y_los_rebotes_no_suman_pasos() {
        assertFalse(muestra(9.81f, 0))
        assertTrue(muestra(12.6f, 400))
        assertFalse(muestra(12.6f, 450))
        assertFalse(muestra(12.6f, 500))
        assertFalse(muestra(9.81f, 520))
        assertFalse(muestra(12.6f, 570))
        assertFalse(muestra(9.81f, 640))
        assertTrue(muestra(12.6f, 720))
    }

    @Test
    fun la_primera_muestra_despues_de_reanudar_establece_la_referencia() {
        assertFalse(muestra(9.81f, 0))
        assertTrue(muestra(12.6f, 400))
        detector.reiniciar()
        assertFalse(muestra(12.6f, 420))
        assertFalse(muestra(9.81f, 440))
        assertTrue(muestra(15f, 820))
    }

    private fun muestra(z: Float, milisegundos: Long): Boolean {
        // Completa los intervalos con muestras cada 20 ms, como en la Activity.
        for (instante in (instanteAnterior + 20) until milisegundos step 20) {
            detector.detectar(0f, 0f, valorAnterior, instante * 1_000_000)
        }
        instanteAnterior = milisegundos
        valorAnterior = z
        return detector.detectar(0f, 0f, z, milisegundos * 1_000_000)
    }
}
