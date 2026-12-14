package com.example.sensorfit

import kotlin.math.abs
import kotlin.math.atan2

internal class DetectorInclinacion {
    var umbral = 8f
    var grados = 0f
        private set
    var carril = 0
        private set
    var calibrado = false
        private set

    private var anteriorNs = -1L
    private var inicioCalibracionNs = -1L
    private var referencia = 0f

    fun reiniciar() {
        anteriorNs = -1L
        inicioCalibracionNs = -1L
        referencia = 0f
        grados = 0f
        carril = 0
        calibrado = false
    }

    fun muestra(x: Float, y: Float, z: Float, ns: Long): Boolean {
        if (ns <= anteriorNs || !x.isFinite() || !y.isFinite() || !z.isFinite()) return false
        if (anteriorNs >= 0 && ns - anteriorNs > 300_000_000L) reiniciar()
        val dt = (ns - anteriorNs) / 1e9f
        anteriorNs = ns

        // Con el teléfono vertical y quieto, la magnitud de la lectura está cerca de 9,8 m/s².
        // Ignoramos muestras con sacudidas fuertes o con el teléfono casi horizontal.
        val magnitudCuadrada = x * x + y * y + z * z
        if (y < 3f || magnitudCuadrada !in 64f..144f) {
            if (!calibrado) inicioCalibracionNs = -1L
            return true
        }

        // En vertical, -atan2(X, Y) hace que una inclinación a la derecha sea positiva.
        val angulo = -atan2(x, y) * 57.29578f
        if (!calibrado) {
            if (inicioCalibracionNs < 0 || abs(angulo - referencia) > 2.5f) {
                inicioCalibracionNs = ns
                referencia = angulo
            }
            calibrado = ns - inicioCalibracionNs >= 700_000_000L
            return true
        }

        grados += (angulo - referencia - grados) * dt / (0.09f + dt)
        carril = carrilSegunAngulo(grados, umbral, carril)
        return true
    }
}
