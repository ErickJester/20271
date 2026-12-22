package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.SeekBar;

public class InstrumentoView extends SeekBar {

    private static final int HUD = Color.parseColor("#5CFF9D");
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arco = new RectF();
    private final float dp;

    public InstrumentoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        setThumb(null);
        setProgressDrawable(null);
        setBackground(null);
        pincel.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        pincel.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onMeasure(int anchoMedida, int altoMedida) {
        int ancho = MeasureSpec.getSize(anchoMedida);
        setMeasuredDimension(ancho, ancho);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radio = Math.min(cx, cy) - 2 * dp;
        float fraccion = getProgress() / (float) getMax();

        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Color.parseColor("#4A5188"));
        canvas.drawCircle(cx, cy, radio, pincel);
        pincel.setColor(Color.parseColor("#0A0C1A"));
        canvas.drawCircle(cx, cy, radio - 4 * dp, pincel);

        float borde = radio - 9 * dp;
        arco.set(cx - borde, cy - borde, cx + borde, cy + borde);
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(4 * dp);
        pincel.setColor(Color.parseColor("#2A2F55"));
        canvas.drawArc(arco, 135, 270, false, pincel);
        pincel.setColor(HUD);
        canvas.drawArc(arco, 135, 270 * fraccion, false, pincel);

        pincel.setStrokeWidth(1.5f * dp);
        pincel.setColor(Color.WHITE);
        for (int i = 0; i <= 10; i++) {
            float largo = (i % 5 == 0 ? 9 : 5) * dp;
            marca(canvas, cx, cy, 135 + 27 * i, radio - 14 * dp - largo, radio - 14 * dp);
        }

        pincel.setStrokeWidth(3 * dp);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        pincel.setColor(Color.parseColor("#FF9A3C"));
        marca(canvas, cx, cy, 135 + 270 * fraccion, 0, radio - 18 * dp);
        pincel.setStrokeCap(Paint.Cap.BUTT);

        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Color.parseColor("#C9D1D9"));
        canvas.drawCircle(cx, cy, 5 * dp, pincel);

        pincel.setColor(HUD);
        pincel.setTextSize(radio * 0.24f);
        canvas.drawText(getProgress() + "%", cx, cy + radio * 0.50f, pincel);
        pincel.setColor(Color.parseColor("#AEB3D9"));
        pincel.setTextSize(radio * 0.15f);
        canvas.drawText(String.valueOf(getContentDescription()), cx, cy + radio * 0.74f, pincel);
    }

    private void marca(Canvas canvas, float cx, float cy, float grados, float desde, float hasta) {
        float coseno = (float) Math.cos(Math.toRadians(grados));
        float seno = (float) Math.sin(Math.toRadians(grados));
        canvas.drawLine(cx + coseno * desde, cy + seno * desde, cx + coseno * hasta, cy + seno * hasta, pincel);
    }

    @Override
    public boolean onTouchEvent(MotionEvent evento) {
        float dx = evento.getX() - getWidth() / 2f;
        float dy = evento.getY() - getHeight() / 2f;
        switch (evento.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (Math.hypot(dx, dy) > Math.min(getWidth(), getHeight()) / 2f) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                apuntar(dx, dy, false);
                return true;
            case MotionEvent.ACTION_MOVE:
                apuntar(dx, dy, true);
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return true;
        }
    }

    private void apuntar(float dx, float dy, boolean arrastrando) {
        if (Math.hypot(dx, dy) < 10 * dp) return;
        double giro = (Math.toDegrees(Math.atan2(dy, dx)) - 135 + 720) % 360;
        if (giro > 270) giro = giro > 315 ? 0 : 270;
        int valor = (int) Math.round(giro / 270 * getMax());
        if (arrastrando && Math.abs(valor - getProgress()) > getMax() / 2) {
            valor = getProgress() > getMax() / 2 ? getMax() : 0;
        }
        setProgress(valor);
        invalidate();
    }
}
