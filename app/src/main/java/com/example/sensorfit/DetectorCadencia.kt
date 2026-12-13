package com.example.sensorfit

import kotlin.math.roundToInt

internal enum class Ritmo(val etiqueta: String) {
    REPOSO("Reposo"),
    CAMINATA("Caminata"),
    TROTE("Trote"),
    CARRERA("Carrera"),
}

/** Recibe exclusivamente picos aceptados. Instantes en la base de elapsedRealtimeNanos. */
internal class DetectorCadencia(
    private val trote: Int = 110,
    private val carrera: Int = 150,
    private val margen: Int = 5,
    private val silencioNs: Long = 2_000_000_000L,
) {
    private val pasos = ArrayDeque<Long>()
    private var media = 0.0
    val ppm
        get() = media.roundToInt()

    var ritmo = Ritmo.REPOSO
        private set

    fun paso(ns: Long) {
        if (ns < 0 || (pasos.isNotEmpty() && ns <= pasos.last())) return
        actualizar(ns)
        pasos.addLast(ns)
        while (pasos.size > 12 || ns - pasos.first() > 4_000_000_000L) pasos.removeFirst()
        if (pasos.size == 1) {
            ritmo = Ritmo.CAMINATA
            return // Aún no hay intervalo para estimar la frecuencia.
        }
        val actual = (60e9 * (pasos.size - 1) / (ns - pasos.first())).coerceAtMost(200.0)
        media = if (media == 0.0) actual else media + 0.45 * (actual - media)
        ritmo =
            when {
                ppm >= carrera || (ritmo == Ritmo.CARRERA && ppm >= carrera - margen) ->
                    Ritmo.CARRERA
                ppm >= trote || (ritmo >= Ritmo.TROTE && ppm >= trote - margen) -> Ritmo.TROTE
                else -> Ritmo.CAMINATA
            }
    }

    fun actualizar(ns: Long) {
        if (pasos.isNotEmpty() && ns - pasos.last() >= silencioNs) reiniciar()
    }

    fun reiniciar() {
        pasos.clear()
        ritmo = Ritmo.REPOSO
        media = 0.0
    }
}
