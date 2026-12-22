package com.example.cubo3d

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.math.roundToInt

// Versión en Kotlin de Perspectiva: la figura se mueve con el dedo.
class PerspectivaKt(context: Context, figura: Int, private val titulo: String) : View(context) {
    private var centerX = 0
    private var centerY = 0
    private val obj = ObjKt(figura)
    private val linea = Paint().apply {
        color = Color.BLACK
        strokeWidth = 5f
        isAntiAlias = true
    }
    private val texto = Paint().apply {
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
    }

    private fun iX(x: Float) = (centerX + x).roundToInt().toFloat()
    private fun iY(y: Float) = (centerY - y).roundToInt().toFloat()

    private fun line(c: Canvas, i: Int, j: Int) {
        val p = obj.vScr[i]!!
        val q = obj.vScr[j]!!
        c.drawLine(iX(p.x), iY(p.y), iX(q.x), iY(q.y), linea)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(Color.YELLOW) // fondo amarillo, como el original
        val maxX = width - 1
        val maxY = height - 1
        val minMaxXY = min(maxX, maxY)
        centerX = maxX / 2
        centerY = maxY / 2
        obj.d = obj.rho * minMaxXY / obj.objSize
        obj.eyeAndScreen()
        for (a in obj.aristas) {
            line(c, a[0], a[1])
        }
        // Encabezado con el nombre del alumno (visible en cada captura)
        texto.textSize = 52f
        texto.isFakeBoldText = true
        c.drawText("Angel Frausto Robles", width / 2f, 190f, texto)
        texto.textSize = 42f
        texto.isFakeBoldText = false
        c.drawText(titulo, width / 2f, 250f, texto)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        // Equivale a mouseDragged: el movimiento del dedo cambia los ángulos y la perspectiva
        if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
            val x = e.x
            val y = e.y
            if (x < 1 || y < 1) return true
            obj.theta = width.toFloat() / x
            obj.phi = height.toFloat() / y
            obj.rho = (obj.phi / obj.theta) * height
            invalidate()
        }
        return true
    }
}
