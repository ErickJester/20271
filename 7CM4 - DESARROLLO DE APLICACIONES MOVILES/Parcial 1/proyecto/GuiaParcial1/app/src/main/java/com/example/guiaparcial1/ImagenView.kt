package com.example.guiaparcial1

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class ImagenView(context: Context, atributos: AttributeSet?) : View(context, atributos) {

    private var iteraciones = 1000
    private var color = Color.RED
    private var bitmap: Bitmap? = null

    fun configurar(iteraciones: Int, color: Int) {
        this.iteraciones = iteraciones
        this.color = color
        generar()
        invalidate()
    }

    override fun onMeasure(anchoSpec: Int, altoSpec: Int) {
        val ancho = MeasureSpec.getSize(anchoSpec)
        setMeasuredDimension(ancho, ancho)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        generar()
    }

    private fun generar() {
        val tam = width
        if (tam <= 0) return
        val bmp = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)

        val vx = intArrayOf(0, tam - 1, 0)
        val vy = intArrayOf(tam - 1, tam - 1, 0)
            val grosor = when {
                iteraciones <= 1000 -> 1
                iteraciones <= 10000 -> 1
                else -> 1
            }
        for (i in 0..2) pintar(bmp, vx[i], vy[i], Color.BLACK, 15)

        var px = (tam * 0.9).toInt()
        var py = (tam * 0.1).toInt()
        pintar(bmp, px, py, Color.GRAY, 15)

        repeat(iteraciones) {
            val n = Random.nextInt(3)
            val pmx = (px + vx[n]) / 2
            val pmy = (py + vy[n]) / 2
            pintar(bmp, pmx, pmy, color, grosor)
            px = pmx
            py = pmy
        }
        bitmap = bmp
    }

    private fun pintar(bmp: Bitmap, x: Int, y: Int, c: Int, grosor: Int) {
        val r = grosor / 2
        for (i in -r..r) for (j in -r..r) {
            val xx = x + i
            val yy = y + j
            if (xx in 0 until bmp.width && yy in 0 until bmp.height) bmp.setPixel(xx, yy, c)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
    }
}
