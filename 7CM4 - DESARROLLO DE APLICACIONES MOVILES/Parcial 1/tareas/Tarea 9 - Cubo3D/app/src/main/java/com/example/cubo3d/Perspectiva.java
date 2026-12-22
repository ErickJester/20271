package com.example.cubo3d;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

// Adaptación de la clase Perspectiva (Canvas de AWT) a una View de Android.
// El cubo se mueve con el dedo, como en el original se movía con el cursor del mouse.
public class Perspectiva extends View {
    int centerX, centerY, maxX, maxY, minMaxXY;
    Obj obj;
    Paint linea = new Paint();
    Paint texto = new Paint();
    String titulo;

    public Perspectiva(Context c, int figura, String titulo) {
        super(c);
        obj = new Obj(figura);
        this.titulo = titulo;
        linea.setColor(Color.BLACK);
        linea.setStrokeWidth(5);
        linea.setAntiAlias(true);
        texto.setColor(Color.BLACK);
        texto.setTextAlign(Paint.Align.CENTER);
    }

    int iX(float x) {
        return Math.round(centerX + x);
    }

    int iY(float y) {
        return Math.round(centerY - y);
    }

    void line(Canvas c, int i, int j) {
        Point2D p = obj.vScr[i], q = obj.vScr[j];
        c.drawLine(iX(p.x), iY(p.y), iX(q.x), iY(q.y), linea);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(Color.YELLOW); // fondo amarillo, como el original
        maxX = getWidth() - 1;
        maxY = getHeight() - 1;
        minMaxXY = Math.min(maxX, maxY);
        centerX = maxX / 2;
        centerY = maxY / 2;
        obj.d = obj.rho * minMaxXY / obj.objSize;
        obj.eyeAndScreen();
        for (int[] a : obj.aristas) {
            line(c, a[0], a[1]);
        }
        // Encabezado con el nombre del alumno (visible en cada captura)
        texto.setTextSize(52);
        texto.setFakeBoldText(true);
        c.drawText("Angel Frausto Robles", getWidth() / 2f, 190, texto);
        texto.setTextSize(42);
        texto.setFakeBoldText(false);
        c.drawText(titulo, getWidth() / 2f, 250, texto);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        // Equivale a mouseDragged: el movimiento del dedo cambia los ángulos y la perspectiva
        if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
            float x = e.getX(), y = e.getY();
            if (x < 1 || y < 1) return true;
            obj.theta = (float) getWidth() / x;
            obj.phi = (float) getHeight() / y;
            obj.rho = (obj.phi / obj.theta) * getHeight();
            invalidate();
        }
        return true;
    }
}
