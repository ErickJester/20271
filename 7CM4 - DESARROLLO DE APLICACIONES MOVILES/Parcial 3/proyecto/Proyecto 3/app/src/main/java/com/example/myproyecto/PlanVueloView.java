package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

public class PlanVueloView extends View {

    private static final int HUD = Color.parseColor("#5CFF9D");
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ruta = new Path();
    private final float dp;
    private Programa programa = Programa.TODOS[0];
    private String duracion = "--";

    public PlanVueloView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        pincel.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    public void mostrar(Programa programa, String duracion) {
        this.programa = programa;
        this.duracion = duracion;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float ancho = getWidth();
        float alto = getHeight();
        boolean despegue = programa.hzEn(1) > programa.hzEn(0);
        float pista = alto - 28 * dp;
        float tierra = pista - 9 * dp;
        float cielo = 36 * dp;
        float x0 = 36 * dp;
        float x1 = ancho - 36 * dp;
        float y0 = despegue ? tierra : cielo;
        float y1 = despegue ? cielo : tierra;
        float control = ancho * (despegue ? 0.55f : 0.45f);

        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Color.parseColor("#0A0C1A"));
        canvas.drawRoundRect(0, 0, ancho, alto, 12 * dp, 12 * dp, pincel);

        pincel.setColor(Color.parseColor("#1D2244"));
        for (int i = 1; i < 6; i++) canvas.drawRect(ancho * i / 6, 0, ancho * i / 6 + dp, pista, pincel);
        for (int i = 1; i < 4; i++) canvas.drawRect(0, pista * i / 4, ancho, pista * i / 4 + dp, pincel);

        pincel.setColor(Color.parseColor("#3A3F45"));
        canvas.drawRect(12 * dp, pista, ancho - 12 * dp, pista + 6 * dp, pincel);
        pincel.setColor(Color.WHITE);
        for (float x = 18 * dp; x < ancho - 28 * dp; x += 20 * dp) {
            canvas.drawRect(x, pista + 2.5f * dp, x + 9 * dp, pista + 3.5f * dp, pincel);
        }

        ruta.reset();
        ruta.moveTo(x0, y0);
        ruta.quadTo(control, tierra, x1, y1);
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(1.5f * dp);
        pincel.setColor(HUD);
        pincel.setPathEffect(new DashPathEffect(new float[]{6 * dp, 5 * dp}, 0));
        canvas.drawPath(ruta, pincel);
        pincel.setPathEffect(null);

        float t = SystemClock.uptimeMillis() % 6000 / 6000f;
        float u = 1 - t;
        float x = u * u * x0 + 2 * u * t * control + t * t * x1;
        float y = u * u * y0 + 2 * u * t * tierra + t * t * y1;
        float dx = u * (control - x0) + t * (x1 - control);
        float dy = u * (tierra - y0) + t * (y1 - tierra);
        float angulo = (float) Math.toDegrees(Math.atan2(dy, dx));
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(Math.max(-25, Math.min(25, angulo)));
        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Color.parseColor("#C9D1D9"));
        pincel.setAlpha((int) (255 * Math.min(1, Math.min(t, u) * 8)));
        canvas.drawPath(CabinaView.silueta(0.55f * dp), pincel);
        canvas.restore();

        pincel.setTextSize(12 * dp);
        pincel.setColor(HUD);
        pincel.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(despegue ? "RUTA DE DESPEGUE" : "RUTA DE ATERRIZAJE", ancho / 2, 17 * dp, pincel);
        pincel.setTextSize(11 * dp);
        canvas.drawText("T " + duracion, ancho / 2, alto - 7 * dp, pincel);
        pincel.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(etiqueta(programa.hzEn(0)), 12 * dp, alto - 7 * dp, pincel);
        pincel.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(etiqueta(programa.hzEn(1)), ancho - 12 * dp, alto - 7 * dp, pincel);

        postInvalidateOnAnimation();
    }

    private static String etiqueta(float hz) {
        String banda;
        if (hz < 4) banda = "δ delta";
        else if (hz < 8) banda = "θ theta";
        else if (hz < 13) banda = "α alfa";
        else banda = "β beta";
        return String.format(Locale.US, "%s %.0f Hz", banda, hz);
    }
}
