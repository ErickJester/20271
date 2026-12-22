package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

public class PortadaView extends View {

    private static final int[] HUMO = {0xFF35B36B, 0xFFF2F4F8, 0xFFE0524A};
    private static final float[][] FORMACION = {{-46, -24}, {0, 0}, {-46, 24}};
    private static final float[][] CUMBRES = {{0, 14}, {0.09f, 26}, {0.18f, 8}, {0.30f, 34},
            {0.42f, 10}, {0.53f, 18}, {0.62f, 5}, {0.78f, 12}, {0.90f, 32}, {1, 16}};

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cielo = new Paint();
    private final Paint sol = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint desvanecido = new Paint();
    private final Paint[] estelas = new Paint[3];
    private final float[][] estrellas = new float[45][3];
    private final Path figura = new Path();
    private final float dp;

    public PortadaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        Random azar = new Random(7);
        for (float[] estrella : estrellas) {
            estrella[0] = azar.nextFloat();
            estrella[1] = azar.nextFloat() * 0.3f;
            estrella[2] = 0.5f + azar.nextFloat();
        }
        for (int i = 0; i < estelas.length; i++) {
            estelas[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            estelas[i].setShader(new LinearGradient(-170 * dp, 0, -28 * dp, 0,
                    HUMO[i] & 0x00FFFFFF, HUMO[i], Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onSizeChanged(int ancho, int alto, int anchoAnterior, int altoAnterior) {
        float horizonte = alto * 0.62f;
        cielo.setShader(new LinearGradient(0, 0, 0, horizonte,
                new int[]{0xFF0F1228, 0xFF2B2358, 0xFF8A3F63, 0xFFE8743B, 0xFFF9C06A},
                new float[]{0f, 0.3f, 0.62f, 0.86f, 1f}, Shader.TileMode.CLAMP));
        sol.setShader(new RadialGradient(ancho * 0.68f, horizonte, 80 * dp,
                new int[]{0xFFFFF1B8, 0xFFFFC65C, 0x00FF9A3C},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        desvanecido.setShader(new LinearGradient(0, alto - 56 * dp, 0, alto,
                0x000F1228, 0xFF0F1228, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float ancho = getWidth();
        float alto = getHeight();
        float horizonte = alto * 0.62f;
        long ahora = SystemClock.uptimeMillis();

        canvas.drawRect(0, 0, ancho, horizonte, cielo);
        pincel.setColor(0xFFFFFFFF);
        for (float[] estrella : estrellas) {
            pincel.setAlpha((int) (70 * estrella[2]));
            canvas.drawCircle(estrella[0] * ancho, estrella[1] * alto, estrella[2] * dp, pincel);
        }
        canvas.drawCircle(ancho * 0.68f, horizonte, 80 * dp, sol);
        dibujarMontanas(canvas, ancho, horizonte);
        dibujarTorre(canvas, ancho * 0.13f, horizonte);
        dibujarHangar(canvas, ancho * 0.87f, horizonte);
        dibujarPista(canvas, ancho, alto, horizonte, ahora);
        dibujarEscuadron(canvas, ancho, alto, ahora);
        canvas.drawRect(0, alto - 56 * dp, ancho, alto, desvanecido);
        postInvalidateOnAnimation();
    }

    private void dibujarMontanas(Canvas canvas, float ancho, float horizonte) {
        figura.reset();
        figura.moveTo(0, horizonte);
        for (float[] cumbre : CUMBRES) figura.lineTo(cumbre[0] * ancho, horizonte - cumbre[1] * dp);
        figura.lineTo(ancho, horizonte);
        figura.close();
        pincel.setColor(0xFF4A2650);
        canvas.drawPath(figura, pincel);
    }

    private void dibujarTorre(Canvas canvas, float x, float base) {
        pincel.setColor(0xFF130F28);
        figura.reset();
        figura.moveTo(x - 8 * dp, base);
        figura.lineTo(x - 5 * dp, base - 52 * dp);
        figura.lineTo(x - 12 * dp, base - 54 * dp);
        figura.lineTo(x - 16 * dp, base - 70 * dp);
        figura.lineTo(x + 16 * dp, base - 70 * dp);
        figura.lineTo(x + 12 * dp, base - 54 * dp);
        figura.lineTo(x + 5 * dp, base - 52 * dp);
        figura.lineTo(x + 8 * dp, base);
        figura.close();
        canvas.drawPath(figura, pincel);
        canvas.drawRect(x - dp, base - 86 * dp, x + dp, base - 70 * dp, pincel);
        pincel.setColor(0xFFF9C06A);
        for (int i = -2; i <= 1; i++) {
            float izquierda = x + i * 6 * dp + dp;
            canvas.drawRect(izquierda, base - 66 * dp, izquierda + 4 * dp, base - 59 * dp, pincel);
        }
        pincel.setColor(0xFFFF5A52);
        canvas.drawCircle(x, base - 87 * dp, 2.5f * dp, pincel);
    }

    private void dibujarHangar(Canvas canvas, float x, float base) {
        pincel.setColor(0xFF130F28);
        canvas.drawArc(x - 40 * dp, base - 32 * dp, x + 40 * dp, base + 32 * dp, 180, 180, true, pincel);
        pincel.setColor(0xFFF9C06A);
        pincel.setAlpha(170);
        canvas.drawRect(x - 18 * dp, base - 16 * dp, x + 18 * dp, base, pincel);
    }

    private void dibujarPista(Canvas canvas, float ancho, float alto, float horizonte, long ahora) {
        pincel.setColor(0xFF16122E);
        canvas.drawRect(0, horizonte, ancho, alto, pincel);
        float centro = ancho / 2;
        float lejos = 12 * dp;
        float cerca = ancho * 0.44f;
        float fondo = alto - horizonte;
        trapecio(horizonte, alto, lejos, cerca, centro);
        pincel.setColor(0xFF2A2948);
        canvas.drawPath(figura, pincel);

        float avance = ahora % 1400 / 1400f;
        for (int i = 0; i < 6; i++) {
            float a = (i + avance) / 6f;
            float t1 = a * a;
            float t2 = Math.min(1, (a + 0.07f) * (a + 0.07f));
            float y = horizonte + t1 * fondo;
            float mitad = lejos + t1 * (cerca - lejos);
            pincel.setColor(0xFFFFC93C);
            canvas.drawCircle(centro - mitad, y, (1 + 2 * t1) * dp, pincel);
            canvas.drawCircle(centro + mitad, y, (1 + 2 * t1) * dp, pincel);
            pincel.setColor(0xFFFFFFFF);
            trapecio(horizonte + t1 * fondo, horizonte + t2 * fondo,
                    (0.5f + 3 * t1) * dp, (0.5f + 3 * t2) * dp, centro);
            canvas.drawPath(figura, pincel);
        }
    }

    private void trapecio(float arriba, float abajo, float medioArriba, float medioAbajo, float centro) {
        figura.reset();
        figura.moveTo(centro - medioArriba, arriba);
        figura.lineTo(centro + medioArriba, arriba);
        figura.lineTo(centro + medioAbajo, abajo);
        figura.lineTo(centro - medioAbajo, abajo);
        figura.close();
    }

    private void dibujarEscuadron(Canvas canvas, float ancho, float alto, long ahora) {
        float avance = ahora % 7000 / 7000f;
        canvas.save();
        canvas.translate(-60 * dp + avance * (ancho + 280 * dp), alto * 0.30f - avance * 30 * dp);
        canvas.rotate(-5);
        for (int i = 0; i < FORMACION.length; i++) {
            canvas.save();
            canvas.translate(FORMACION[i][0] * dp, FORMACION[i][1] * dp);
            trapecioEstela();
            canvas.drawPath(figura, estelas[i]);
            pincel.setColor(0xFFE3E7EE);
            canvas.drawPath(CabinaView.silueta(0.65f * dp), pincel);
            pincel.setColor(0xFF2E4A62);
            canvas.drawOval(2.6f * dp, -5.9f * dp, 11.7f * dp, -2.6f * dp, pincel);
            canvas.restore();
        }
        canvas.restore();
    }

    private void trapecioEstela() {
        figura.reset();
        figura.moveTo(-28 * dp, -dp);
        figura.lineTo(-170 * dp, -6 * dp);
        figura.lineTo(-170 * dp, 6 * dp);
        figura.lineTo(-28 * dp, dp);
        figura.close();
    }
}
