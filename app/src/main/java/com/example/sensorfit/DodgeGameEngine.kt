package com.example.sensorfit

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class Fase {
    INICIO,
    CALIBRANDO,
    CUENTA,
    JUEGO,
    PAUSA,
    FIN,
}

internal enum class Tipo {
    PULSO,
    CAJA,
    GOLPE,
    BARRERA,
}

/** Posición del jugador en anchos de carril (-1, 0, 1). Tiempo relativo al impacto. */
internal class Oleada(val tipo: Tipo, val carril: Int, val vuelo: Float) {
    var edad = 0f
    val aviso =
        when (tipo) {
            Tipo.GOLPE -> 1.15f
            Tipo.BARRERA -> 0.95f
            else -> 0.5f
        }
    val restante
        get() = aviso + vuelo - edad

    val progreso
        get() = (edad - aviso) / vuelo

    val radio
        get() =
            when (tipo) {
                Tipo.PULSO -> 0.38f
                Tipo.GOLPE -> 0.58f
                else -> 0.62f
            }

    val ventana
        get() = if (tipo == Tipo.GOLPE) 0.14f else vuelo * 0.13f

    var impacto = false

    // En la barrera el carril indicado es la única salida.
    fun ocupa(i: Int) = if (tipo == Tipo.BARRERA) i != carril else i == carril
}

internal object Colisiones {
    fun toca(o: Oleada, x: Float): Boolean {
        if (abs(o.restante) > o.ventana) return false
        for (i in -1..1) if (o.ocupa(i) && abs(x - i) < o.radio) return true
        return false
    }
}

internal class Generador(private val azar: Random = Random.Default) {
    fun siguiente(nivel: Int, jugador: Float): Oleada {
        val tipo =
            when (azar.nextInt(10)) {
                in 0..2 -> Tipo.CAJA
                3,
                4 -> Tipo.GOLPE
                5,
                6 -> Tipo.BARRERA
                else -> Tipo.PULSO
            }
        val objetivo = jugador.roundToInt().coerceIn(-1, 1)
        val carril =
            when {
                tipo == Tipo.BARRERA ->
                    if (objetivo == 0) (if (azar.nextBoolean()) 1 else -1) else 0
                azar.nextBoolean() -> objetivo
                else -> azar.nextInt(-1, 2)
            }
        val base =
            when (tipo) {
                Tipo.CAJA -> 1.65f
                Tipo.PULSO -> 0.93f
                Tipo.GOLPE -> 0.4f
                Tipo.BARRERA -> 1.1f
            }
        return Oleada(tipo, carril, base * (1f - 0.055f * (nivel - 1)) + azar.nextFloat() * 0.16f)
    }

    fun intervalo(nivel: Int) = 0.12f + azar.nextFloat() * 0.42f + (8 - nivel) * 0.055f
}

internal class DodgeGameEngine(
    recordAnterior: Int = 0,
    private val guardar: (Int) -> Unit = {},
    private val generador: Generador = Generador(),
) {
    var fase = Fase.INICIO
        private set

    var vidas = 3
        private set

    var tiempo = 0f
        private set

    var esquivas = 0
        private set

    val puntos
        get() = (tiempo * 10).toInt() + esquivas * 25

    val nivel
        get() = (1 + (tiempo / 15).toInt()).coerceAtMost(8)

    var record = recordAnterior
        private set

    private var mejorInicial = record
    val nuevoRecord
        get() = puntos > mejorInicial

    var x = 0f
        private set

    var cuenta = 0f
        private set

    var invulnerable = 0f
        private set

    var oleada: Oleada? = null
        private set

    private var espera = 0f

    fun empezar() {
        vidas = 3
        esquivas = 0
        tiempo = 0f
        invulnerable = 0f
        espera = 0f
        x = 0f
        oleada = null
        mejorInicial = record
        fase = Fase.CALIBRANDO
    }

    fun recalibrar() {
        if (fase != Fase.FIN && fase != Fase.INICIO) fase = Fase.CALIBRANDO
    }

    fun listo() {
        if (fase != Fase.CALIBRANDO) return
        cuenta = 3f
        fase = Fase.CUENTA
    }

    fun pausa() {
        if (fase != Fase.INICIO && fase != Fase.FIN) fase = Fase.PAUSA
        persistir()
    }

    private fun persistir() {
        if (record > 0) guardar(record)
    }

    fun avanzar(segundos: Float, carril: Int) {
        if (!segundos.isFinite() || segundos <= 0 || fase !in fasesActivas) return
        // Subpasos para no atravesar la ventana de colisión con frames lentos.
        var pendiente = segundos.coerceAtMost(0.25f)
        while (pendiente > 0f && fase in fasesActivas) {
            val dt = minOf(pendiente, 1f / 90)
            pendiente -= dt
            x += (carril.coerceIn(-1, 1) - x).coerceIn(-6f * dt, 6f * dt)
            if (fase == Fase.CUENTA) {
                cuenta -= dt
                if (cuenta <= 0) fase = Fase.JUEGO
                continue
            }
            tiempo += dt
            invulnerable = maxOf(0f, invulnerable - dt)
            espera -= dt
            // Una sola oleada activa garantiza una ruta libre aun en el nivel máximo.
            if (oleada == null && espera <= 0) oleada = generador.siguiente(nivel, x)
            val o = oleada
            if (o != null) {
                o.edad += dt
                if (!o.impacto && invulnerable <= 0 && Colisiones.toca(o, x)) {
                    o.impacto = true
                    vidas--
                    invulnerable = 1.6f
                    if (vidas == 0) fase = Fase.FIN
                }
                if (o.restante < -o.ventana - 0.12f) {
                    if (!o.impacto) esquivas++
                    oleada = null
                    espera = generador.intervalo(nivel)
                }
            }
            record = maxOf(record, puntos)
            if (fase == Fase.FIN) persistir()
        }
    }

    private companion object {
        val fasesActivas = setOf(Fase.JUEGO, Fase.CUENTA)
    }
}
