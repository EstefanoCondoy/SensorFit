package com.example.sensorfit

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withSave
import kotlin.math.*

class PetAnimationView(context: Context, attrs: AttributeSet?) : Escena(context, attrs) {
    internal var emocion = Emocion.NEUTRAL
    var noche = false
    var contacto = false
    private var sombra = 0f
    private var miedo = 0f
    private var dormir = 0f
    private var orejas = 0f
    private val dia = degradado(0xffbc94, 0xffebbc, 150f)
    private val nocturno = degradado(0x272456, 0x9f80cf, 160f)
    private val corazon = trazo("M0 7 C-3 4 -12 -1 -7 -6 Q-3 -9 0 -5 Q3 -9 7 -6 C12 -1 3 4 0 7Z")
    private val oreja = trazo("M-8 -5 Q-6 -19 6 -12 C23 -2 29 25 16 34 Q4 40 -3 19Z")
    private val marca =
        trazo(
            "M-30 15 Q-28 5 -14 2 C-6 0 -10 -32 0 -33 C10 -32 6 0 14 2 Q28 5 30 15 Q28 32 0 33 Q-28 32 -30 15Z"
        )
    private val boca = trazo("M-10 16 Q0 20 10 16 Q9 30 0 30 Q-9 30 -10 16Z")
    private val nariz = trazo("M-7 9 C-7 4 7 4 7 9 Q0 20 -7 9Z")
    private val cola = trazo("M0 2 Q22 4 21 -18 C19 -28 35 -27 39 -14 Q46 12 5 18Z")
    private val tinta = 0x542e39
    private val miel = 0xf8a34e
    private val crema = 0xfff2d4

    private fun mezclar(a: Int, b: Int) = ColorUtils.blendARGB(opaco(a), opaco(b), sombra)

    private fun acercar(v: Float, destino: Boolean, rapidez: Float) =
        (v + dt * rapidez * (if (destino) 1 else -1)).coerceIn(0f, 1f)

    override fun Canvas.pintar() {
        val a = encuadrar(220f)
        val triste = emocion == Emocion.TRISTE
        val asustado = emocion == Emocion.ASUSTADO
        val emocionado = emocion == Emocion.EMOCIONADO
        val feliz = emocion == Emocion.FELIZ || emocionado || portada
        val duerme = emocion == Emocion.DORMIDO
        val tranquilo = emocion == Emocion.TRANQUILO
        val caricia = contacto && !duerme
        sombra = acercar(sombra, noche, 0.85f)
        miedo = acercar(miedo, asustado && !contacto, if (contacto) 0.72f else 3f)
        dormir = acercar(dormir, duerme, 1.4f)
        orejas = acercar(orejas, triste || asustado || duerme, 3f)
        fondo(dia, a, 220f)
        fondo(nocturno, a, 220f, (255 * sombra).toInt())
        val astro = a * 0.65f
        circulo(astro, 40f, 33f, 0xfff5c2, 64)
        circulo(astro, 40f, 20f, 0xfff7ca)
        circulo(astro + 8, 34f, 17f, 0x494078, (255 * sombra).toInt())
        for (i in 0..28) {
            val x = -a + (i * 91f) % (2 * a)
            val y = 10 + (i * 37f) % 100
            val radio = 1.7f + sin(t * 2 + i)
            val brillo = (sombra * 235).toInt()
            linea(x - radio, y, x + radio, y, 1.2f, crema, brillo)
            linea(x, y - radio, x, y + radio, 1.2f, crema, brillo)
        }
        for (i in -2..2) {
            val x = i * 155f - 90 + sin(t * 0.4f) * 5
            val y = 52f + (i % 2) * 15
            val luz = ((1 - sombra) * 168).toInt()
            caja(x - 33, y, 66f, 12f, 6f, crema, luz)
            circulo(x, y, 16f, crema, luz)
            circulo(x + 15, y, 10f, crema, luz)
        }
        ovalo(-a, 156f, a * 1.3f, 62f, mezclar(0xe59795, 0x5b5396))
        ovalo(a, 158f, a * 1.3f, 48f, mezclar(0xcd8293, 0x51417c))
        caja(-a, 149f, a * 2, 80f, 0f, mezclar(0x986698, 0x382e60))
        for (i in -6..6) {
            val x = i * 52f
            val y = 157f + abs(i % 3) * 7
            circulo(x, y, 2.5f, 0xffdb99)
            for (j in 0..4) circulo(x + cos(j * 1.257f) * 4, y + sin(j * 1.257f) * 4, 2f, crema)
        }
        ovalo(0f, 186f, 95f, 22f, 0x2d1d4c, 125)
        ovalo(0f, 181f, 91f, 22f, 0x694797)
        ovalo(0f, 177f, 91f, 21f, 0xd5b0fa)
        ovalo(0f, 178f, 76f, 16f, 0xbb8bda)
        ovalo(0f, 178f, 53f, 10f, 0x855399)
        val brinco = if (emocionado) abs(sin(t * 10)) * 12 else 0f
        translate(sin(t * 42) * miedo * 2, 170f - brinco)
        val escala = ajustar(a, if (portada) 81f else 95f)
        scale(escala, escala)
        withSave {
            translate(30f, -18f)
            rotate(
                -20 +
                    30 * orejas +
                    sin(t * (if (caricia || feliz) 13f else 4f)) * (19 - 16 * orejas)
            )
            forma(cola, miel, tinta, 3f)
            circulo(30f, -14f, 8f, crema)
        }
        val aire = sin(t * (if (duerme) 2f else 3.7f)) * 1.7f
        ovalo(0f, -23f, 39f, 35f, tinta)
        ovalo(0f, -24f, 36f, 33f, miel)
        ovalo(0f, -20f, 21f, 28f, crema)
        for (i in -1..1 step 2) {
            ovalo(i * 23f, 4f, 16f, 11f, tinta)
            ovalo(i * 23f, 3f, 13f, 9f, crema)
            linea(i * 24f, 9f, i * 24f, 6f, 2f, 0xe5b585)
        }
        caja(-31f, -47f, 62f, 16f, 8f, 0x733f9d)
        circulo(0f, -30f, 9f, tinta)
        circulo(0f, -30f, 7f, 0xffc053)
        circulo(-2f, -32f, 2f, crema)
        withSave {
            translate(0f, -82f + aire + orejas * 6 + dormir * 22)
            rotate(
                when {
                    triste -> sin(t * 3) * 10
                    caricia -> sin(t * 5) * 6
                    duerme -> -9f
                    else -> sin(t * 1.7f) * 3
                }
            )
            ovalo(0f, 0f, 56f, 47f, tinta)
            ovalo(0f, 0f, 53f, 44f, miel)
            ovalo(0f, 13f, 51f, 30f, 0xffc175)
            forma(marca, crema)
            for (i in -1..1 step 2) {
                withSave {
                    scale(i.toFloat(), 1f)
                    withSave {
                        translate(39f, -26f)
                        rotate(-25 + orejas * 33 + sin(t * 5) * 4 - brinco)
                        forma(oreja, 0xaf572f, tinta, 3f)
                        ovalo(10f, 7f, 6f, 14f, 0xd97440)
                    }
                    ovalo(34f, 12f, 8f, 4.5f, 0xff896c)
                    val cerrado = duerme || tranquilo || caricia || emocionado || t % 3.9f > 3.75f
                    if (cerrado) {
                        drawArc(
                            13f,
                            -6f,
                            30f,
                            6f,
                            if (duerme || tranquilo) 15f else 195f,
                            150f,
                            false,
                            tinta(tinta, 3.5f),
                        )
                    } else {
                        ovalo(22f, -1f, 7f + miedo, 9f + miedo, 0x331e31)
                        circulo(20f, -4f, 3f, 0xffffff)
                        circulo(24f, 2f, 1.5f, 0xffda9c)
                        if (triste) ovalo(25f, 9f, 3f, 4f, 0x91e0fc)
                    }
                    linea(15f, -17f - orejas * 4, 23f, -18f + orejas * 2, 3f, tinta)
                }
            }
            forma(nariz, tinta)
            ovalo(-2f, 8f, 2f, 1f, crema)
            when {
                asustado || triste ->
                    drawArc(-7f, 19f, 7f, 29f, 200f, 140f, false, tinta(tinta, 2.5f))
                feliz || caricia -> {
                    forma(boca, tinta)
                    ovalo(0f, 26f, 6.5f, 6f, 0xff7482)
                }
                else -> drawArc(-9f, 11f, 9f, 22f, 10f, 160f, false, tinta(tinta, 2.5f))
            }
        }
        if (caricia || emocionado || portada) {
            for (i in 0..3) {
                val p = if (portada) i * 0.24f else (t * 0.65f + i * 0.25f) % 1
                withSave {
                    translate((if (i % 2 == 0) -1 else 1) * (62 + sin(p * 6) * 8), -90 - p * 70)
                    scale(1 - p * 0.5f, 1 - p * 0.5f)
                    forma(corazon, 0xff4e75, 0xfff2d4, 1.8f)
                }
            }
        }
        if (duerme)
            for (i in 0..2) rotulo(
                "Z",
                47f + i * 12,
                -86f - i * 16 + sin(t * 3) * 4,
                14f + i * 3,
                crema,
            )
    }
}
