package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.widget.Button;

public class BotonDespegue extends Button {

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path forma = new Path();
    private final Path franja = new Path();
    private final float dp;

    public BotonDespegue(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float ancho = getWidth();
        float alto = getHeight();
        forma.reset();
        forma.addRoundRect(0, 0, ancho, alto, 14 * dp, 14 * dp, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(forma);
        canvas.drawColor(Color.parseColor("#FFC93C"));
        pincel.setColor(Color.parseColor("#15182E"));
        for (float x = -alto; x < ancho; x += 24 * dp) {
            franja.reset();
            franja.moveTo(x, alto);
            franja.lineTo(x + 12 * dp, alto);
            franja.lineTo(x + 12 * dp + alto, 0);
            franja.lineTo(x + alto, 0);
            franja.close();
            canvas.drawPath(franja, pincel);
        }
        canvas.drawRoundRect(36 * dp, 8 * dp, ancho - 36 * dp, alto - 8 * dp, 8 * dp, 8 * dp, pincel);
        canvas.restore();
        super.onDraw(canvas);
    }
}
