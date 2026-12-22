package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

public class HangarView extends View {

    private static final float[][] NUBES_LEJANAS = {
            {0.05f, 0.24f, 0.6f}, {0.38f, 0.12f, 0.45f}, {0.66f, 0.36f, 0.7f}, {0.90f, 0.16f, 0.5f}};
    private static final float[][] NUBES_CERCANAS = {{0.20f, 0.68f, 1.1f}, {0.75f, 0.80f, 1.3f}};
    private static final float[] SIERRA_LEJANA = {26, 46, 30, 58, 34, 42, 24, 50};
    private static final float[] SIERRA_CERCANA = {14, 28, 18, 36, 10, 24, 16, 32};

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cielo = new Paint();
    private final Paint estela = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path figura = new Path();
    private final Path marco = new Path();
    private final float dp;

    public HangarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        estela.setStrokeWidth(2 * dp);
        estela.setShader(new LinearGradient(-200 * dp, 0, -20 * dp, 0,
                0x00FFFFFF, 0xAAFFFFFF, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onSizeChanged(int ancho, int alto, int anchoAnterior, int altoAnterior) {
        cielo.setShader(new LinearGradient(0, 0, 0, alto,
                new int[]{0xFF0B1640, 0xFF1F4E8C, 0xFF7FBDE8},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        marco.reset();
        marco.addRoundRect(0, 0, ancho, alto, 18 * dp, 18 * dp, Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float ancho = getWidth();
        float alto = getHeight();
        float segundos = SystemClock.uptimeMillis() % 3600000 / 1000f;

        canvas.save();
        canvas.clipPath(marco);
        canvas.drawRect(0, 0, ancho, alto, cielo);

        pincel.setColor(0x33FFE9A8);
        canvas.drawCircle(ancho * 0.84f, alto * 0.22f, 26 * dp, pincel);
        pincel.setColor(0xFFFFE9A8);
        canvas.drawCircle(ancho * 0.84f, alto * 0.22f, 13 * dp, pincel);

        pincel.setColor(0x55FFFFFF);
        for (float[] nube : NUBES_LEJANAS) dibujarNube(canvas, nube, ancho, alto, 12 * dp * segundos);
        pincel.setColor(0xFF2E5286);
        dibujarSierra(canvas, SIERRA_LEJANA, ancho, alto, 10 * dp * segundos);
        pincel.setColor(0xFF142446);
        dibujarSierra(canvas, SIERRA_CERCANA, ancho, alto, 28 * dp * segundos);

        dibujarJet(canvas,
                ancho * 0.17f + (float) Math.sin(segundos * 0.6f) * 8 * dp,
                alto * 0.22f + (float) Math.sin(segundos * 0.9f) * 4 * dp,
                -3, 0.6f * dp, segundos);

        float vaiven = (float) Math.sin(segundos * 1.3f);
        canvas.save();
        canvas.translate(ancho * 0.56f, alto * 0.43f + vaiven * 4 * dp);
        canvas.rotate(-4 + vaiven * 1.5f);
        canvas.drawLine(-200 * dp, 21 * dp, -20 * dp, 21 * dp, estela);
        canvas.drawLine(-200 * dp, -2 * dp, -70 * dp, -2 * dp, estela);
        canvas.restore();
        dibujarJet(canvas, ancho * 0.56f, alto * 0.43f + vaiven * 4 * dp,
                -4 + vaiven * 1.5f, 1.5f * dp, segundos);

        pincel.setColor(0x40FFFFFF);
        for (float[] nube : NUBES_CERCANAS) dibujarNube(canvas, nube, ancho, alto, 75 * dp * segundos);
        canvas.restore();
        postInvalidateOnAnimation();
    }

    private void dibujarNube(Canvas canvas, float[] nube, float ancho, float alto, float avance) {
        float periodo = ancho + 140 * dp;
        float x = ((nube[0] * periodo - avance) % periodo + periodo) % periodo - 70 * dp;
        float y = nube[1] * alto;
        float s = nube[2] * dp;
        figura.reset();
        figura.addOval(x - 32 * s, y - 6 * s, x + 32 * s, y + 10 * s, Path.Direction.CW);
        figura.addCircle(x - 9 * s, y - 4 * s, 12 * s, Path.Direction.CW);
        figura.addCircle(x + 10 * s, y - s, 10 * s, Path.Direction.CW);
        canvas.drawPath(figura, pincel);
    }

    private void dibujarSierra(Canvas canvas, float[] alturas, float ancho, float alto, float avance) {
        float paso = ancho / alturas.length;
        float inicio = -(avance % ancho);
        figura.reset();
        figura.moveTo(inicio, alto);
        for (int i = 0; i <= alturas.length * 2; i++) {
            figura.lineTo(inicio + i * paso, alto - alturas[i % alturas.length] * dp);
        }
        figura.lineTo(inicio + alturas.length * 2 * paso, alto);
        figura.close();
        canvas.drawPath(figura, pincel);
    }

    private void dibujarJet(Canvas canvas, float x, float y, float giro, float escala, float segundos) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(giro);
        canvas.scale(escala, escala);

        float llama = 17 + 3 * (float) Math.sin(segundos * 5);
        pincel.setColor(0xFFFF8A3C);
        triangulo(canvas, -41, -4, -41 - llama, 0, -41, 4);
        pincel.setColor(0xFFFFE27A);
        triangulo(canvas, -41, -2, -41 - llama * 0.55f, 0, -41, 2);

        pincel.setColor(0xFFD3DAE3);
        canvas.drawPath(CabinaView.silueta(1), pincel);

        pincel.setColor(0xFF98A4B3);
        figura.reset();
        figura.moveTo(10, 4);
        figura.lineTo(-6, 14);
        figura.lineTo(-16, 14);
        figura.lineTo(-10, 3);
        figura.close();
        canvas.drawPath(figura, pincel);
        canvas.drawRect(-24, -0.4f, 28, 0.4f, pincel);

        pincel.setColor(0xFF1F3B57);
        canvas.drawOval(2, -9.5f, 18, -3.5f, pincel);
        pincel.setColor(0xFF9FD0F0);
        canvas.drawOval(8, -8.6f, 14, -6.8f, pincel);

        pincel.setColor(0xFF2E9E5B);
        canvas.drawRect(-36, -15, -34, -10, pincel);
        pincel.setColor(0xFFFFFFFF);
        canvas.drawRect(-34, -15, -32, -10, pincel);
        pincel.setColor(0xFFD7443E);
        canvas.drawRect(-32, -15, -30, -10, pincel);
        canvas.restore();
    }

    private void triangulo(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3) {
        figura.reset();
        figura.moveTo(x1, y1);
        figura.lineTo(x2, y2);
        figura.lineTo(x3, y3);
        figura.close();
        canvas.drawPath(figura, pincel);
    }
}
