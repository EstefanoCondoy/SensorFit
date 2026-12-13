package com.example.sensorfit

internal enum class Emocion(val nombre: String) {
    NEUTRAL("En espera"),
    FELIZ("Feliz"),
    ACARICIADO("Disfrutando"),
    EMOCIONADO("¡Emocionado!"),
    TRISTE("Quiere atención"),
    ASUSTADO("Asustado"),
    TRANQUILO("Tranquilo"),
    DORMIDO("Dormido"),
}

internal enum class Fuente {
    PROXIMIDAD,
    PALMA,
    NINGUNA;

    companion object {
        fun elegir(proximidad: Boolean, luz: Boolean, palma: Boolean = false) =
            when {
                proximidad && !(palma && luz) -> PROXIMIDAD
                luz -> PALMA
                else -> NINGUNA
            }
    }
}

internal class PetStateMachine(
    var caricias: Int = 0,
    var felicidad: Int = 35,
    var calmado: Boolean = false,
) {
    var cerca: Boolean? = null
        private set

    private var contacto = 0L
    private var espera = 0L
    private var ultima = -10000L
    private var repetida = false
    private var noche = false

    fun iniciar(ms: Long, oscuro: Boolean) {
        cerca = null
        espera = ms
        noche = oscuro
        ultima = -10000L
        repetida = false
    }

    fun mano(nueva: Boolean, ms: Long): Boolean {
        if (cerca == nueva) return false
        val cuenta = nueva && cerca == false
        cerca = nueva
        if (nueva) contacto = ms else espera = ms
        if (cuenta) {
            repetida = ms - ultima < 4000
            ultima = ms
            caricias++
            felicidad = (felicidad + 8).coerceAtMost(100)
        }
        return cuenta
    }

    fun estado(ms: Long, oscuro: Boolean): Emocion {
        if (oscuro != noche) {
            noche = oscuro
            calmado = false
            espera = ms
            repetida = false
        }
        val duracion = ms - contacto
        if (noche && cerca == true && duracion >= 1500) calmado = true
        return when {
            noche && !calmado -> Emocion.ASUSTADO
            cerca == true && noche && duracion >= 5500 -> Emocion.DORMIDO
            cerca == true && (noche || duracion >= 4000) -> Emocion.TRANQUILO
            repetida && ms - ultima < 950 -> Emocion.EMOCIONADO
            cerca == true -> Emocion.ACARICIADO
            ms - espera >= 20000 -> Emocion.TRISTE
            noche -> Emocion.TRANQUILO
            ms - espera < 4500 -> Emocion.FELIZ
            else -> Emocion.NEUTRAL
        }
    }
}
