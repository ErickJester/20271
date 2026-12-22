package com.example.koch;

import android.content.Context;
import android.graphics.*;
import android.view.View;

// Versión Android de K.java (copo de Koch): JPanel/Graphics pasan a View/Canvas.
public class K extends View {
    float x, y, dir;
    int level;
    int color;
    Canvas cv;
    Paint p = new Paint();

    public K(Context c, int level, int color) {
        super(c);
        this.level = level;
        this.color = color;
        p.setStrokeWidth(4);
        p.setAntiAlias(true);
    }

    @Override
    protected void onDraw(Canvas g) {
        cv = g;
        int length = getWidth() / 2;
        y = (float) (getHeight() / 2 + Math.sin(Math.toRadians(30)) * length / 2);
        x = getWidth() / 4;
        g.drawColor(Color.WHITE);
        p.setColor(color);
        dir = 0;
        dK(length, level);
        dir -= 120;
        dK(length, level);   // el K.java original llama a drawKoch, que no existe: es dK
        dir -= 120;
        dK(length, level);

        // Encabezado con el nombre del alumno y los datos de la figura
        Paint pn = new Paint();
        pn.setColor(Color.BLACK);
        pn.setTextSize(48);
        pn.setFakeBoldText(true);
        pn.setTextAlign(Paint.Align.CENTER);
        g.drawText("Angel Frausto Robles", getWidth() / 2f, 190, pn);
        pn.setFakeBoldText(false);
        pn.setTextSize(40);
        g.drawText("Iteraciones: " + level, getWidth() / 2f, 250, pn);
    }

    public void dK(double len, int n) {
        if (n == 0) {
            double dirRad = Math.toRadians(dir);
            double xInc = len * Math.cos(dirRad);
            double yInc = len * Math.sin(dirRad);
            float x1 = x + (float) xInc;
            float y1 = y + (float) yInc;
            cv.drawLine(x, y, x1, y1, p);
            x = x1;
            y = y1;
        } else {
            dK(len /= 3, --n);
            dir += 60;
            dK(len, n);
            dir -= 120;
            dK(len, n);
            dir += 60;
            dK(len, n);
        }
    }
}
