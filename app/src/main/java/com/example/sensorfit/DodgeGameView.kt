package com.example.sensorfit

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import androidx.core.graphics.withSave
import kotlin.math.*

class DodgeGameView(context: Context, attrs: AttributeSet?) : Escena(context, attrs) {
    internal var motor = DodgeGameEngine()
    var destino = 0

    private var final = 0f
    private var anterior = Fase.INICIO
    private var pista = 0f
    private val cielo = degradado(0x363d37, 0x9c9e60, 180f)
    private val suelo = degradado(0x384236, 0x202820, 420f)
    private val casco = trazo("M-37 -54 Q-37 -91 0 -91 Q37 -91 37 -54 L41 -46 Q0 -53 -41 -46Z")
    private val camuflaje =
        trazo("M-32 -71 Q-13 -64 -20 -83 L-9 -87 Q3 -77 -6 -69 L-15 -66 L-18 -59 L-35 -58Z")
    private val bota = trazo("M9 -15 H25 L27 -9 Q37 -9 35 0 H8Z")
    private val estrella = trazo("M0 -8 L2 -3 L8 -2 L4 2 L5 8 L0 5 L-5 8 L-4 2 L-8 -2 L-2 -3Z")
    private val guante =
        trazo("M-16 -10 Q-30 -9 -26 3 Q-22 16 0 17 Q25 16 22 -7 Q21 -22 2 -23 Q-17 -23 -16 -10Z")
    private val borde = 0x171f22
    private val oliva = 0x91a85d
    private val naranja = 0xff8739
    private val crema = 0xffedb1
    private val numeros = arrayOf("", "1", "2", "3")
    private val niveles = Array(9) { "NIVEL $it" }

    override fun Canvas.pintar() {
        if (!portada && animar) {
            motor.avanzar(dt, destino)
        }
        val fase = motor.fase
        if (fase != anterior) {
            anterior = fase
            final = 0f
        }
        final += dt
        if (!animar && fase == Fase.FIN) final = 3f
        val a = encuadrar(if (portada) 200f else 420f)
        pista = min(a / 1.75f, 125f)
        paisaje(a)
        if (portada) {
            translate(0f, 171f)
            scale(1.45f, 1.45f)
            soldado(0f, 0f, false)
            return
        }
        if (fase == Fase.INICIO || fase == Fase.CALIBRANDO) {
            translate(0f, 352f)
            scale(2f, 2f)
            withSave { soldado(0f, 0f, false) }
            translate(0f, -134f)
            val giro = if (fase == Fase.INICIO) sin(t * 3) * 19 else 0f
            for (i in -1..1 step 2) {
                linea(i * 24f, 0f, i * 34f, 0f, 2f, crema)
                linea(i * 34f, 0f, i * 30f, 4f, 2f, crema)
                linea(i * 34f, 0f, i * 30f, -4f, 2f, crema)
            }
            rotate(giro)
            caja(-12f, -21f, 24f, 42f, 5f, crema)
            caja(-10f, -18f, 20f, 32f, 3f, 0x344739)
            circulo(0f, 17f, 1.5f, borde)
            return
        }

        val o = motor.oleada
        if (o != null) for (i in -1..1) if (o.ocupa(i)) peligro(i, o)
        val golpe =
            if (fase == Fase.FIN) max(0f, 1f - final * 2)
            else max(0f, (motor.invulnerable - 1.15f) / 0.45f)
        val celebra = fase == Fase.FIN && motor.nuevoRecord && final > 0.55f
        withSave {
            translate(motor.x * pista, 381f - if (celebra) abs(sin(final * 7)) * 14 else 0f)
            val s = min(0.92f, pista / 106f)
            scale(s, s)
            withSave { soldado((destino - motor.x).coerceIn(-1f, 1f), golpe, celebra) }
            if (motor.invulnerable > 0 && fase != Fase.FIN) {
                drawCircle(0f, -43f, 55f, tinta(0xffed94, 3f, (140 + 110 * sin(t * 19)).toInt()))
            }
            if (golpe > 0) {
                for (i in 0..11) {
                    val r = 45 + (1 - golpe) * 42
                    circulo(
                        cos(i * 2.4f) * r,
                        -48 + sin(i * 2.4f) * r,
                        5f * golpe,
                        if (i % 2 == 0) crema else naranja,
                    )
                }
                rotulo("−1", 0f, -116 - (1 - golpe) * 38, 28f, 0xffba73)
            }
        }
        when (fase) {
            Fase.PAUSA,
            Fase.FIN -> {
                caja(-a, 0f, a * 2, 420f, 0f, 0x10170e, 112)
                rotulo(if (fase == Fase.PAUSA) "PAUSA" else "FIN DE PARTIDA", 0f, 172f, 30f, crema)
                if (celebra) {
                    rotulo("¡Nuevo récord!", 0f, 221f, 25f, 0xf1ff8b)
                    for (i in 0..24) {
                        circulo(
                            -a + (i * 49f) % (a * 2),
                            (i * 71f + final * 102) % 420,
                            3f,
                            if (i % 2 == 0) naranja else crema,
                        )
                    }
                }
                if (fase == Fase.FIN && final > 3f) animar = false
            }
            Fase.CUENTA ->
                rotulo(numeros[ceil(motor.cuenta).toInt().coerceIn(1, 3)], 0f, 210f, 78f, crema)
            Fase.JUEGO ->
                if (motor.tiempo < 120f && motor.tiempo % 15 < 1.3f)
                    rotulo(
                        niveles[motor.nivel],
                        0f,
                        276f,
                        22f,
                        crema,
                        ((1.3f - motor.tiempo % 15) * 255).toInt(),
                    )
            else -> Unit
        }
    }

    private fun Canvas.paisaje(a: Float) {
        fondo(cielo, a, 420f)
        circulo(a * 0.6f, 39f, 24f, 0xffd67d, 155)
        for (i in -9..9) {
            val x = i * 53f
            val y = 24f + (i * i % 5) * 7
            caja(x - 20, y, 41f, 62f, 1f, 0x303f34)
            linea(x, y, x, y - 18, 2f, 0x303f34)
            for (j in -1..1) caja(x + j * 11 - 2, y + 6, 5f, 3f, 0f, 0xffd07a, 155)
        }
        withSave {
            clipRect(-a, 68f, a, 420f)
            fondo(suelo, a, 420f)
        }
        for (i in -3..3 step 2) {
            val exterior = abs(i) == 3
            val x = pista * i / 2
            linea(x, 70f, x, 420f, if (exterior) 5f else 1f, if (exterior) 0x778267 else 0x57624c)
            for (j in 0..9) {
                val y = 73 + (j * 39 + motor.tiempo * 104) % 390
                if (exterior) {
                    linea(x, y, x, y + 17, 5f, 0xe7bb58)
                    caja(x + sign(x) * 12 - 6, y, 12f, 31f, 2f, 0x63724a)
                } else linea(x, y, x, y + 12, 2f, 0x91987a)
            }
        }
    }

    private fun Canvas.soldado(lado: Float, golpe: Float, celebra: Boolean) {
        ovalo(0f, 1f, 40f, 7f, borde, 155)
        rotate(lado * 14 + golpe * 23)
        for (i in -1..1 step 2) {
            withSave {
                scale(i.toFloat(), 1f)
                forma(bota, 0x49382f, borde, 3f)
                linea(9f, -2f, 33f, -2f, 3f, borde)
            }
        }
        translate(0f, sin(t * 4) * 1.8f)
        caja(-25f, -43f, 50f, 32f, 7f, borde)
        caja(-21f, -40f, 42f, 25f, 6f, 0x657c47)
        for (i in -1..1 step 2) {
            withSave {
                scale(i.toFloat(), 1f)
                caja(3f, -29f, 13f, 12f, 2f, oliva)
                translate(23f, -29f)
                rotate(if (celebra) -148f else -28f + 9 * sin(t * 4))
                linea(0f, 0f, 0f, 13f, 15f, borde)
                circulo(0f, 11f, 7f, 0x714830)
                linea(-4f, 8f, 4f, 8f, 2f, 0xcc8c54)
            }
        }
        caja(-35f, -72f, 70f, 46f, 22f, borde)
        caja(-31f, -67f, 62f, 37f, 17f, 0xe49356)
        caja(-33f, -55f, 66f, 20f, 8f, borde)
        caja(-29f, -52f, 58f, 13f, 5f, 0x295057)
        for (i in -1..1 step 2) {
            linea(i * 20f, -46f, i * 11f, -44f, 4f, if (golpe > 0) naranja else 0x8cfff1)
        }
        forma(casco, oliva, borde, 3f)
        forma(camuflaje, 0x5b733e)
        ovalo(22f, -65f, 9f, 6f, 0x657638)
        caja(-39f, -58f, 78f, 9f, 4f, 0x3c5039)
        translate(0f, -68f)
        forma(estrella, crema)
    }

    private fun Canvas.peligro(i: Int, o: Oleada) {
        val x = i * pista
        val alerta = if (o.tipo == Tipo.GOLPE) 0xff5037 else naranja
        if (o.progreso < 0 || o.tipo == Tipo.GOLPE) {
            caja(
                x - pista * 0.47f,
                72f,
                pista * 0.94f,
                328f,
                8f,
                alerta,
                (75 + 35 * sin(t * 18)).toInt(),
            )
            circulo(x, 109f, 18f, alerta)
            rotulo("!", x, 118f, 25f, borde)
        }
        if (o.progreso < 0 || o.impacto) return
        withSave {
            translate(x, 72 + 268 * o.progreso)
            val s = min(1f, pista / 90)
            scale(s, s)
            when (o.tipo) {
                Tipo.PULSO -> {
                    for (j in -1..1) linea(
                        j * 7f,
                        -12f,
                        j * 7f,
                        -63f + abs(j) * 28,
                        5f,
                        naranja,
                        156,
                    )
                    circulo(0f, 0f, 17f, naranja)
                    circulo(0f, 0f, 11f, crema)
                    circulo(-3f, -4f, 5f, 0xffffff)
                }
                Tipo.GOLPE -> {
                    forma(guante, 0xe84b36, borde, 3f)
                    caja(-15f, -33f, 30f, 13f, 3f, crema)
                    linea(-9f, -14f, 8f, -14f, 4f, 0xff9673)
                }
                Tipo.BARRERA -> {
                    caja(-38f, -17f, 76f, 34f, 5f, borde)
                    for (k in -2..2) linea(k * 13f - 5, -11f, k * 13f + 5, 11f, 7f, naranja)
                }
                Tipo.CAJA -> {
                    caja(-30f, -30f, 60f, 60f, 5f, borde)
                    caja(-27f, -27f, 54f, 54f, 4f, 0x92592e)
                    for (k in -1..1 step 2) linea(-20f, k * 20f, 20f, k * -20f, 7f, 0xe29f50)
                    drawRoundRect(-24f, -24f, 24f, 24f, 2f, 2f, tinta(0xf7b95e, 4f))
                }
            }
        }
    }
}
