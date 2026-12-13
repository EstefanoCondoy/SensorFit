package com.example.sensorfit

import kotlin.math.sqrt

internal class DetectorPasos {
    var impulso = 0f
        private set

    private var ultimoEventoNs: Long? = null
    private var ultimoPasoNs: Long? = null
    private var nivelBase = 0f
    private var listoParaPico = true

    fun reiniciar() {
        impulso = 0f
        ultimoEventoNs = null
        ultimoPasoNs = null
        listoParaPico = true
    }

    fun detectar(x: Float, y: Float, z: Float, instanteNs: Long): Boolean {
        if (instanteNs < 0 || !x.isFinite() || !y.isFinite() || !z.isFinite()) return false
        // La magnitud permite trabajar con el teléfono en distintas orientaciones.
        val magnitud = sqrt(x * x + y * y + z * z)
        if (!magnitud.isFinite()) return false
        val anterior = ultimoEventoNs
        if (anterior == null || instanteNs - anterior > MAX_PAUSA_MUESTRAS_NS) {
            reiniciar()
            ultimoEventoNs = instanteNs
            nivelBase = magnitud
            return false
        }
        if (instanteNs <= anterior) return false

        // El promedio adapta su peso al tiempo entre muestras para seguir la gravedad.
        val segundos = (instanteNs - anterior) / 1_000_000_000f
        ultimoEventoNs = instanteNs
        nivelBase += (magnitud - nivelBase) * segundos / (0.8f + segundos)
        impulso = magnitud - nivelBase

        // El umbral bajo rearma el detector. El intervalo mínimo descarta rebotes.
        if (impulso <= UMBRAL_REARME) listoParaPico = true
        if (!listoParaPico || impulso < UMBRAL_PASO) return false
        listoParaPico = false

        val pasoAnterior = ultimoPasoNs
        if (pasoAnterior != null && instanteNs - pasoAnterior < INTERVALO_PASOS_NS) {
            return false
        }
        ultimoPasoNs = instanteNs
        return true
    }

    private companion object {
        const val UMBRAL_PASO = 1.6f
        const val UMBRAL_REARME = 0.55f
        const val INTERVALO_PASOS_NS = 300_000_000L
        const val MAX_PAUSA_MUESTRAS_NS = 1_000_000_000L
    }
}
