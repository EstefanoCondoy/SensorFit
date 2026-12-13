package com.example.sensorfit

/** Filtro temporal para sensores de luz que pueden enviar sólo los cambios. Tiempo en ms. */
internal class DetectorAmbiente(
    private val oscuro: Float = 10f,
    private val claro: Float = 25f,
    private val persistencia: Long = 1200,
    private val estabilizacion: Long = 800,
    var noche: Boolean = false,
) {
    private var media = Float.NaN
    private var anterior = -1L
    private var candidato = -1L
    private var cubierto = false
    private var esperarHasta = 0L

    fun actualizar(lux: Float?, cerca: Boolean, ms: Long): Boolean {
        if (ms < anterior || ms < 0) return noche
        if (cerca || cubierto) {
            media = Float.NaN
            candidato = -1L
            cubierto = cerca
            esperarHasta = ms + estabilizacion
        } else if (ms >= esperarHasta && lux != null && lux.isFinite() && lux >= 0) {
            val dt = (ms - anterior).toFloat()
            media = if (media.isNaN()) lux else media + (lux - media) * dt / (300f + dt)
            val cambio = if (noche) media > claro else media < oscuro
            if (!cambio) candidato = -1L
            else if (candidato < 0) candidato = ms
            else if (ms - candidato >= persistencia) {
                noche = !noche
                candidato = -1L
            }
        }
        anterior = ms
        return noche
    }
}
