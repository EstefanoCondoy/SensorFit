package com.example.sensorfit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class GraficaView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val tiempos = LongArray(360)
    private val datos = Array(4) { FloatArray(tiempos.size) }
    private val marcas = BooleanArray(tiempos.size)
    private val colores = intArrayOf(0xff58efb4.toInt(), 0xff67c2ff.toInt(), 0xffffa363.toInt(), -1)
    private val pincel =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = resources.displayMetrics.density * 1.5f }
    private var siguiente = 0
    private var tam = 0

    fun borrar() {
        tam = 0
        siguiente = 0
        invalidate()
    }

    fun agregar(ns: Long, valores: FloatArray, impulso: Float, paso: Boolean) {
        tiempos[siguiente] = ns
        for (i in 0..2) datos[i][siguiente] = valores[i]
        datos[3][siguiente] = impulso
        marcas[siguiente] = paso
        siguiente = (siguiente + 1) % tiempos.size
        tam = minOf(tam + 1, tiempos.size)
    }

    override fun onDraw(canvas: Canvas) {
        val centro = height / 2f
        pincel.color = 0x554f7894
        canvas.drawLine(0f, centro, width.toFloat(), centro, pincel)
        if (tam < 1) return
        val n = tiempos.size
        val ultimo = (siguiente + n - 1) % n
        var x = width.toFloat()
        for (j in 0 until tam) {
            val i = (ultimo + n - j) % n
            val previo = (i + 1) % n
            val px = width * (1f - (tiempos[ultimo] - tiempos[i]) / 6e9f)
            if (px < 0) break
            if (marcas[i]) {
                pincel.color = 0xffd29cff.toInt()
                canvas.drawLine(px, 0f, px, height.toFloat(), pincel)
            }
            if (j > 0 && tiempos[previo] - tiempos[i] < 300_000_000L) {
                for (k in datos.indices) {
                    pincel.color = colores[k]
                    canvas.drawLine(
                        x,
                        centro - datos[k][previo] * centro / 17,
                        px,
                        centro - datos[k][i] * centro / 17,
                        pincel,
                    )
                }
            }
            x = px
        }
    }
}
