package com.example.sensorfit

internal class DetectorPalma {
    enum class Estado { LUZ_INSUFICIENTE, DESCUBIERTO, CUBIERTO }

    private var referenciaLux: Float? = null
    private var cubierto = false

    fun reiniciar() {
        referenciaLux = null
        cubierto = false
    }

    fun evaluar(lux: Float): Estado {
        val referencia = referenciaLux
        if (referencia == null) {
            // La primera lectura útil se toma con el sensor descubierto.
            if (lux < LUZ_MINIMA_LUX) return Estado.LUZ_INSUFICIENTE
            referenciaLux = lux
            return Estado.DESCUBIERTO
        }

        // Dos umbrales evitan que pequeñas fluctuaciones cuenten como otra palma.
        if (lux <= referencia * FRACCION_CUBIERTO) cubierto = true
        if (lux >= referencia * FRACCION_DESCUBIERTO) cubierto = false
        return if (cubierto) Estado.CUBIERTO else Estado.DESCUBIERTO
    }

    private companion object {
        const val LUZ_MINIMA_LUX = 5f
        const val FRACCION_CUBIERTO = 0.40f
        const val FRACCION_DESCUBIERTO = 0.65f
    }
}
