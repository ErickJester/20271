package com.example.guiaparcial1

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class PatronView(context: Context, atributos: AttributeSet?) : View(context, atributos) {

    var alTerminar: ((Boolean) -> Unit)? = null

    private val patronValido = listOf(1, 0, 2)

    private val fx = floatArrayOf(0.12f, 0.39f, 0.89f, 0.62f)
    private val fy = floatArrayOf(0.72f, 0.28f, 0.28f, 0.72f)

    private val puntos = Array(4) { FloatArray(2) }
    private var radio = 0f
    private val tocados = ArrayList<Int>()
    private val trazo = Path()
    private var x = 0f
    private var y = 0f
    private var dibujando = false
    private var terminado = false
    private var valido = false

    private val pincelPunto = Paint().apply {
        color = Color.GRAY
        isAntiAlias = true
    }
    private val pincelLinea = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        radio = w * 0.07f
        for (i in 0..3) {
            puntos[i][0] = w * fx[i]
            puntos[i][1] = h * fy[i]
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (i in 0..3) canvas.drawCircle(puntos[i][0], puntos[i][1], radio, pincelPunto)

        pincelLinea.color = when {
            !terminado -> Color.BLUE
            valido -> Color.rgb(0, 150, 0)
            else -> Color.RED
        }
        canvas.drawPath(trazo, pincelLinea)
        if (dibujando && tocados.isNotEmpty()) {
            val u = puntos[tocados.last()]
            canvas.drawLine(u[0], u[1], x, y, pincelLinea)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        x = event.x
        y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                tocados.clear()
                trazo.reset()
                terminado = false
                dibujando = true
                registrarPunto()
            }
            MotionEvent.ACTION_MOVE -> registrarPunto()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dibujando = false
                terminado = true
                valido = tocados == patronValido
                alTerminar?.invoke(valido)
            }
        }
        invalidate()
        return true
    }

    private fun registrarPunto() {
        for (i in 0..3) {
            if (i in tocados) continue
            val dx = x - puntos[i][0]
            val dy = y - puntos[i][1]
            if (dx * dx + dy * dy <= radio * radio) {
                if (tocados.isEmpty()) trazo.moveTo(puntos[i][0], puntos[i][1])
                else trazo.lineTo(puntos[i][0], puntos[i][1])
                tocados.add(i)
                return
            }
        }
    }
}
