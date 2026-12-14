package com.example.sensorfit

import kotlin.math.abs

/** En vertical, Z positivo es antihorario. Expresamos el giro hacia la derecha como positivo. */
internal class DetectorGiroscopio {
    var umbral = 8f
    var sesgo = 0f
        private set

    var grados = 0f
        private set

    var carril = 0
        private set

    var calibrado = false
        private set

    private var anterior = -1L
    private var inicio = -1L
    private var muestras = 0
    private var filtrada = 0f

    fun reiniciar() {
        anterior = -1L
        inicio = -1L
        muestras = 0
        calibrado = false
        grados = 0f
        sesgo = 0f
        filtrada = 0f
        carril = 0
    }

    fun muestra(x: Float, y: Float, z: Float, ns: Long): Boolean {
        if (ns <= anterior || !x.isFinite() || !y.isFinite() || !z.isFinite()) return false
        if (anterior >= 0 && ns - anterior > 300_000_000L) reiniciar()
        val dt = (ns - anterior) / 1e9f
        anterior = ns
        if (!calibrado) {
            if (x * x + y * y + z * z > 0.12f * 0.12f || (muestras > 0 && abs(z - sesgo) > 0.05f)) {
                inicio = -1L
                muestras = 0
                sesgo = 0f
                return true
            }
            if (inicio < 0) inicio = ns
            muestras++
            sesgo += (z - sesgo) / muestras
            calibrado = ns - inicio >= 900_000_000L && muestras >= 15
            return true
        }
        val velocidad = z - sesgo
        val entrada = if (abs(velocidad) < 0.025f) 0f else velocidad
        // Filtro de primer orden. Integramos la velocidad media del intervalo.
        val previa = filtrada
        filtrada += (entrada - filtrada) * dt / (0.025f + dt)
        grados -= (previa + filtrada) * 0.5f * dt * 57.29578f
        carril = carrilSegunAngulo(grados, umbral, carril)
        return true
    }
}

internal fun carrilSegunAngulo(grados: Float, umbral: Float, carrilActual: Int): Int =
    when {
        grados >= umbral -> 1
        grados <= -umbral -> -1
        grados > umbral * 0.6f && carrilActual == 1 -> 1
        grados < -umbral * 0.6f && carrilActual == -1 -> -1
        else -> 0
    }
