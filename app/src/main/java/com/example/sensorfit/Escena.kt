package com.example.sensorfit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.PathParser
import androidx.core.graphics.withSave
import kotlin.math.min

/** Cada escena trabaja en unidades lógicas. Las siluetas y gradientes se crean una sola vez. */
abstract class Escena(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    protected val pincel =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    protected var t = 0f
    protected var dt = 0f
    private var previo = 0L
    var portada = false
    var animar = false
        set(valor) {
            if (field == valor) return
            field = valor
            previo = 0
            invalidate()
        }

    final override fun onDraw(canvas: Canvas) {
        val ahora = drawingTime
        dt = if (previo == 0L || !animar) 0f else ((ahora - previo) / 1000f).coerceIn(0f, 0.25f)
        previo = ahora
        t += dt
        canvas.withSave { canvas.pintar() }
        if (animar && isShown) postInvalidateOnAnimation()
    }

    protected abstract fun Canvas.pintar()

    protected fun Canvas.encuadrar(alto: Float): Float {
        val escala = height / alto
        translate(width * 0.5f, 0f)
        scale(escala, escala)
        return width / escala / 2f
    }

    protected fun trazo(datos: String): Path = PathParser.createPathFromPathData(datos)

    protected fun degradado(inicio: Int, fin: Int, alto: Float) =
        LinearGradient(0f, 0f, 0f, alto, opaco(inicio), opaco(fin), Shader.TileMode.CLAMP)

    protected fun opaco(color: Int) = color or Color.BLACK

    protected fun tinta(color: Int, grosor: Float = 0f, alfa: Int = 255): Paint {
        pincel.color = opaco(color)
        pincel.alpha = alfa.coerceIn(0, 255)
        pincel.style = if (grosor > 0) Paint.Style.STROKE else Paint.Style.FILL
        pincel.strokeWidth = grosor
        return pincel
    }

    protected fun Canvas.fondo(shader: Shader, ancho: Float, alto: Float, alfa: Int = 255) {
        tinta(0xffffff, alfa = alfa).shader = shader
        drawRect(-ancho, 0f, ancho, alto, pincel)
        pincel.shader = null
    }

    protected fun Canvas.circulo(x: Float, y: Float, r: Float, color: Int, alfa: Int = 255) =
        drawCircle(x, y, r, tinta(color, alfa = alfa))

    protected fun Canvas.ovalo(
        x: Float,
        y: Float,
        a: Float,
        b: Float,
        color: Int,
        alfa: Int = 255,
    ) = drawOval(x - a, y - b, x + a, y + b, tinta(color, alfa = alfa))

    protected fun Canvas.caja(
        x: Float,
        y: Float,
        a: Float,
        b: Float,
        r: Float,
        color: Int,
        alfa: Int = 255,
    ) = drawRoundRect(x, y, x + a, y + b, r, r, tinta(color, alfa = alfa))

    protected fun Canvas.linea(
        x: Float,
        y: Float,
        x2: Float,
        y2: Float,
        g: Float,
        color: Int,
        alfa: Int = 255,
    ) = drawLine(x, y, x2, y2, tinta(color, g, alfa))

    protected fun Canvas.forma(path: Path, color: Int, borde: Int = color, g: Float = 0f) {
        drawPath(path, tinta(color))
        if (g > 0) drawPath(path, tinta(borde, g))
    }

    protected fun Canvas.rotulo(
        texto: String,
        x: Float,
        y: Float,
        tam: Float,
        color: Int,
        alfa: Int = 255,
    ) {
        tinta(color, alfa = alfa).apply {
            textSize = tam
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        drawText(texto, x, y, pincel)
    }

    protected fun ajustar(ancho: Float, maximo: Float) = min(1f, ancho / maximo)
}
