package com.example.materialdesign.activity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

// Versión Android de la clase K del escritorio (JPanel): mismo algoritmo recursivo dK().
public class K extends View {
    float x, y, dir;
    int level;
    final Paint pincel = new Paint();

    public K(Context c, int level, int color) {
        super(c);
        this.level = level;
        setBackgroundColor(Color.WHITE);
        pincel.setColor(color);
        pincel.setStrokeWidth(3f);
        pincel.setAntiAlias(true);
    }

    @Override
    protected void onDraw(Canvas g) {
        int length = getWidth() / 2;
        y = (float) (getHeight() / 2 + Math.sin(Math.toRadians(30)) * length / 2);
        x = getWidth() / 4;
        dir = 0;
        dK(g, length, level);
        dir -= 120;
        dK(g, length, level);
        dir -= 120;
        dK(g, length, level);
    }

    public void dK(Canvas g, double len, int n) {
        if (n == 0) {
            double dirRad = Math.toRadians(dir);
            double xInc = len * Math.cos(dirRad); // incremento en x
            double yInc = len * Math.sin(dirRad); // incremento en y
            float x1 = x + (float) xInc;
            float y1 = y + (float) yInc;
            g.drawLine(x, y, x1, y1, pincel);
            x = x1;
            y = y1;
        } else {
            len /= 3;
            n--;
            dK(g, len, n);
            dir += 60;
            dK(g, len, n);
            dir -= 120;
            dK(g, len, n);
            dir += 60;
            dK(g, len, n);
        }
    }
}
