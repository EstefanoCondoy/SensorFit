package com.example.sensorfit

import com.example.sensorfit.DetectorPalma.Estado.CUBIERTO
import com.example.sensorfit.DetectorPalma.Estado.DESCUBIERTO
import com.example.sensorfit.DetectorPalma.Estado.LUZ_INSUFICIENTE
import org.junit.Assert.assertEquals
import org.junit.Test

class DetectorPalmaTest {
    private val detector = DetectorPalma()

    @Test
    fun espera_luz_suficiente_para_calibrar() {
        assertEquals(LUZ_INSUFICIENTE, detector.evaluar(1f))
        assertEquals(DESCUBIERTO, detector.evaluar(80f))
        assertEquals(CUBIERTO, detector.evaluar(10f))
    }

    @Test
    fun mantiene_el_estado_hasta_recuperar_suficiente_luz() {
        assertEquals(DESCUBIERTO, detector.evaluar(100f))
        assertEquals(DESCUBIERTO, detector.evaluar(50f))
        assertEquals(CUBIERTO, detector.evaluar(40f))
        assertEquals(CUBIERTO, detector.evaluar(55f))
        assertEquals(DESCUBIERTO, detector.evaluar(65f))
        assertEquals(CUBIERTO, detector.evaluar(25f))
    }

    @Test
    fun recalibra_con_la_luz_del_nuevo_ambiente() {
        detector.evaluar(200f)
        assertEquals(CUBIERTO, detector.evaluar(60f))

        detector.reiniciar()
        assertEquals(DESCUBIERTO, detector.evaluar(60f))
        assertEquals(DESCUBIERTO, detector.evaluar(45f))
        assertEquals(CUBIERTO, detector.evaluar(20f))
    }
}
