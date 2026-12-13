package com.example.sensorfit

import org.junit.Assert.*
import org.junit.Test

class DetectorCadenciaTest {
    private val detector = DetectorCadencia()
    private var ms = 0L

    private fun pasos(intervalo: Int, cantidad: Int = 20) {
        repeat(cantidad) {
            ms += intervalo
            detector.paso(ms * 1_000_000)
        }
    }

    @Test
    fun intensidad_y_silencio() {
        assertEquals(Ritmo.REPOSO, detector.ritmo)
        pasos(750)
        assertEquals(80, detector.ppm)
        assertEquals(Ritmo.CAMINATA, detector.ritmo)
        pasos(500)
        assertEquals(Ritmo.TROTE, detector.ritmo)
        pasos(400)
        assertEquals(150, detector.ppm)
        assertEquals(Ritmo.CARRERA, detector.ritmo)
        detector.actualizar((ms + 2000) * 1_000_000)
        assertEquals(0, detector.ppm)
        assertEquals(Ritmo.REPOSO, detector.ritmo)
    }

    @Test
    fun pausa_y_reinicio_no_reutilizan_intervalos() {
        pasos(300)
        assertEquals(200, detector.ppm)
        detector.reiniciar()
        pasos(350, 1)
        assertEquals(0, detector.ppm)
        pasos(600, 1)
        assertEquals(100, detector.ppm)
        detector.paso(ms * 1_000_000)
        detector.paso(0)
        assertEquals(100, detector.ppm)
        pasos(2600, 1)
        assertEquals(Ritmo.CAMINATA, detector.ritmo)
        assertEquals(0, detector.ppm)
    }

    @Test
    fun histeresis_en_ambos_limites() {
        pasos(360)
        pasos(410)
        assertEquals(Ritmo.CARRERA, detector.ritmo)
        pasos(500)
        pasos(560)
        assertEquals(Ritmo.TROTE, detector.ritmo)
        pasos(650)
        assertEquals(Ritmo.CAMINATA, detector.ritmo)
    }

    @Test
    fun solo_los_picos_aceptados_alimentan_la_cadencia() {
        val acelerometro = DetectorPasos()
        for (i in 0..300) {
            val ns = i * 20_000_000L
            val z = if (i % 25 == 5 || i % 25 == 8) 13f else 9.81f
            if (acelerometro.detectar(0f, 0f, z, ns)) detector.paso(ns)
        }
        assertEquals(120, detector.ppm)
    }
}
