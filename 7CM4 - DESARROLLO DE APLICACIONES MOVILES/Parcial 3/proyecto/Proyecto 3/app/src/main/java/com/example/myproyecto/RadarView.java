package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

public class RadarView extends View {

    private static final int HUD = Color.parseColor("#5CFF9D");
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barrido = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private boolean enlazado;

    public RadarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
    }

    public void setEnlazado(boolean enlazado) {
        this.enlazado = enlazado;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int ancho, int alto, int anchoAnterior, int altoAnterior) {
        barrido.setShader(new SweepGradient(ancho / 2f, alto / 2f,
                new int[]{0x005CFF9D, 0x005CFF9D, 0x995CFF9D}, new float[]{0f, 0.7f, 1f}));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radio = Math.min(cx, cy) - 2 * dp;

        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Color.parseColor("#06130D"));
        canvas.drawCircle(cx, cy, radio, pincel);

        canvas.save();
        canvas.rotate(SystemClock.uptimeMillis() % 4000 * 360f / 4000, cx, cy);
        canvas.drawCircle(cx, cy, radio, barrido);
        pincel.setColor(HUD);
        canvas.drawRect(cx, cy - dp / 2, cx + radio, cy + dp / 2, pincel);
        canvas.restore();

        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(dp);
        pincel.setColor(HUD);
        pincel.setAlpha(110);
        for (int i = 1; i <= 3; i++) canvas.drawCircle(cx, cy, radio * i / 3, pincel);
        canvas.drawLine(cx - radio, cy, cx + radio, cy, pincel);
        canvas.drawLine(cx, cy - radio, cx, cy + radio, pincel);
        pincel.setAlpha(255);

        if (enlazado) {
            canvas.save();
            canvas.translate(cx + radio * 0.34f, cy - radio * 0.34f);
            canvas.rotate(-40);
            pincel.setStyle(Paint.Style.FILL);
            pincel.setColor(Color.WHITE);
            canvas.drawPath(CabinaView.silueta(0.3f * dp), pincel);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
