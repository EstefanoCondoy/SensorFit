package com.example.sensorfit

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import androidx.core.graphics.withSave
import kotlin.math.*

class MotionSceneView(context: Context, attrs: AttributeSet?) : Escena(context, attrs) {
    internal var ritmo = Ritmo.REPOSO
    var ppm = 0
    private var fase = 0f
    private var recorrido = 0f
    private var premio = 0f

    fun detenerCelebracion() {
        premio = 0f
    }

    private val cielo = degradado(0x11455a, 0xa4ffcb, 150f)
    private val monte = trazo("M0 136 L0 98 L36 75 L52 79 L108 38 L170 92 L192 84 L240 106 V136Z")
    private val nieve = trazo("M75 62 L108 38 L142 68 L114 55 L109 61 L103 51Z")
    private val loma = trazo("M0 145 V106 Q44 76 96 105 T192 105 Q215 95 240 106 V145Z")
    private val pino =
        trazo("M0 0 L-11 22 L-6 21 L-15 36 L-10 35 L-19 49 H19 L10 35 L15 36 L6 21 L11 22Z")
    private val camiseta =
        trazo("M-10 0 Q-6 -13 -11 -33 Q-11 -47 1 -46 Q14 -45 13 -30 L9 -5 L12 0Z")
    private val panel = trazo("M-10 0 L-9 -30 Q-6 -13 10 -10 L12 0Z")
    private val pelo =
        trazo(
            "M-10 -53 Q-18 -69 -4 -73 Q5 -77 16 -71 L12 -70 L18 -67 Q15 -62 8 -63 L-1 -64 L-4 -55Z"
        )
    private val zapatilla = trazo("M-6 -3 L1 -4 Q6 0 14 1 Q18 2 16 6 H-6Z")
    private val piel = 0xffae72
    private val tinta = 0x112038

    fun celebrar() {
        premio = 1.8f
    }

    override fun Canvas.pintar() {
        val ancho = encuadrar(200f)
        val activo = ritmo != Ritmo.REPOSO
        val frecuencia = if (activo) (if (ppm == 0) 75 else ppm) / 60f else 0f
        recorrido += dt * frecuencia * 62
        fase = (fase + dt * frecuencia * PI.toFloat()) % 6.283185f
        fondo(cielo, ancho, 200f)
        val sol = if (portada) 32f else ancho * 0.58f
        circulo(sol, 49f, 39f, 0xfff7ad, 34)
        circulo(sol, 49f, 29f, 0xfff7ad, 60)
        circulo(sol, 49f, 20f, 0xfff4bd)
        for (i in -4..4) {
            withSave {
                translate(i * 240f - 157 - recorrido * 0.09f % 240, 0f)
                forma(monte, 0x43828b)
                forma(nieve, 0xaedbcf)
            }
            withSave {
                translate(i * 240f - recorrido * 0.26f % 240, 0f)
                forma(loma, 0x246c69)
            }
        }
        for (i in -((ancho / 34).toInt() + 1)..((ancho / 34).toInt() + 4)) {
            withSave {
                val s = 0.51f + abs(i % 3) * 0.28f
                translate(i * 34f - recorrido * 0.52f % 102, 141 - 49 * s)
                scale(s, s)
                forma(pino, if (s > 1) 0x0b4447 else 0x125556)
            }
        }
        caja(-ancho, 136f, ancho * 2, 64f, 0f, 0x12343b)
        for (y in 138..199 step 20) linea(-ancho, y.toFloat(), ancho, y.toFloat(), 1.4f, 0x458183)
        for (i in -12..12) {
            val x = 64f * i - recorrido % 64
            linea(x, 186f, x + 30, 186f, 2f, 0x99e9d0)
            linea(x + 17, 140f, x - 22, 200f, 1f, 0x458183)
        }
        val modo = if (portada) Ritmo.CARRERA else ritmo
        val paso = if (portada) 1.18f else fase
        val fuerza = modo.ordinal.toFloat()
        val zancada = if (modo == Ritmo.REPOSO) 0f else sin(paso)
        val salto = abs(zancada) * fuerza * 3
        ovalo(0f, 169f, 34f - salto, 5f, 0x061e28, 155)
        translate(0f, 112f - salto)
        pierna(-zancada, -cos(paso), fuerza, true)
        pierna(zancada, cos(paso), fuerza, false)
        rotate(3f + fuerza * 5)
        translate(0f, sin(t * 3f) * 1.1f)
        brazo(zancada, fuerza, true)
        linea(0f, -41f, 0f, -52f, 12f, 0xd8744d)
        forma(camiseta, 0x40f4ac, tinta, 2f)
        forma(panel, 0x0caa85)
        linea(-6f, -7f, 8f, -3f, 2f, 0xd3ff79)
        caja(-10f, -2f, 20f, 8f, 3f, tinta)
        ovalo(2f, -59f, 12f, 13f, piel)
        circulo(13f, -56f, 2.2f, piel)
        forma(pelo, tinta)
        linea(-11f, -64f, 12f, -65f, 3.8f, 0x47faaa)
        linea(6f, -60f, 14f, -60f, 4f, tinta)
        linea(9f, -61f, 11f, -61f, 1.5f, 0xaaffdd)
        circulo(-3f, -57f, 3f, 0xf89565)
        brazo(-zancada, fuerza, false)
        if (premio > 0) {
            premio -= dt
            for (i in 0..25) {
                val a = i * 2.4f
                val r = 42f + (1.8f - premio) * 58
                circulo(
                    cos(a) * r,
                    sin(a) * r - 15,
                    2.6f,
                    if (i % 2 == 0) 0xffdf68 else 0x72ffcd,
                    (premio * 255).toInt(),
                )
            }
        }
    }

    private fun Canvas.pierna(onda: Float, retorno: Float, fuerza: Float, lejos: Boolean) {
        withSave {
            translate(if (lejos) -4f else 4f, 0f)
            val flexion = if (fuerza == 0f) 6f else 10 + max(0f, retorno) * fuerza * 25
            rotate(-onda * (13 + fuerza * 10) - flexion * 0.48f)
            val color = if (lejos) 0xb96951 else piel
            linea(0f, 0f, 0f, 26f, 10f, color)
            linea(0f, 0f, 0f, 15f, 15f, if (lejos) tinta else 0x26365a)
            linea(-5f, 2f, -5f, 15f, 2f, 0x67e6af)
            translate(0f, 26f)
            rotate(flexion)
            linea(0f, 0f, 0f, 24f, 8f, color)
            linea(0f, 14f, 0f, 24f, 9f, 0xe2fff4)
            translate(0f, 25f)
            rotate(-flexion * 0.25f)
            forma(zapatilla, 0xff713d, tinta, 1.6f)
            linea(-5f, 5f, 15f, 5f, 2.4f, 0xffefce)
        }
    }

    private fun Canvas.brazo(onda: Float, fuerza: Float, lejos: Boolean) {
        withSave {
            translate(if (lejos) 5f else -5f, -36f)
            val color = if (lejos) 0xc16e50 else piel
            rotate(8 + fuerza * 7 - onda * (20 + fuerza * 9))
            linea(0f, 0f, 0f, 19f, 9f, color)
            linea(0f, 0f, 0f, 6f, 12f, 0x07987a)
            translate(0f, 19f)
            rotate(-18 - fuerza * 25)
            linea(0f, 0f, 0f, 18f, 7.5f, color)
            linea(-4f, 14f, 4f, 14f, 3.8f, tinta)
            circulo(0f, 20f, 5f, color)
        }
    }
}
