package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

public class CabinaView extends View {

    private static final int HUD = Color.parseColor("#5CFF9D");
    private static final float[][] CAZA = {
            {42, 0}, {30, -3}, {20, -4}, {12, -10}, {2, -9}, {-4, -5}, {-24, -5},
            {-32, -20}, {-39, -20}, {-36, -5}, {-42, -4}, {-42, 3}, {-24, 4},
            {-34, 9}, {-24, 9}, {-12, 5}, {-16, 14}, {-6, 14}, {10, 5}, {30, 3}};

    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trazo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private boolean despegue;
    private boolean alterna;
    private boolean volando;
    private boolean terminado;
    private int brillo = 60;
    private float avance;
    private float hz;
    private float fase;
    private float recorrido;
    private long anterior;

    public CabinaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        trazo.setStyle(Paint.Style.STROKE);
        trazo.setStrokeWidth(1.5f * dp);
        texto.setFakeBoldText(true);
    }

    public void iniciar(Programa programa, int brillo) {
        this.despegue = programa.hzEn(1) > programa.hzEn(0);
        this.alterna = programa.alterna;
        this.brillo = brillo;
        this.hz = programa.hzEn(0);
        this.avance = 0;
        this.volando = true;
        this.terminado = false;
        this.anterior = SystemClock.uptimeMillis();
        invalidate();
    }

    public void actualizar(float avance, float hz) {
        this.avance = Math.max(0, Math.min(1, avance));
        this.hz = hz;
    }

    public void terminar() {
        avance = 1;
        volando = false;
        terminado = true;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long ahora = SystemClock.uptimeMillis();
        float segundos = Math.min(0.1f, (ahora - anterior) / 1000f);
        anterior = ahora;
        if (volando) {
            fase = (fase + segundos * 0.4f) % 1f;
            recorrido = (recorrido + segundos * 60 * dp) % 100000f;
        }

        float ancho = getWidth();
        float alto = getHeight();
        float suelo = alto * 0.82f;
        dibujarCielo(canvas, ancho, alto, suelo);
        dibujarDatos(canvas, ancho, alto);

        float altura = despegue ? avance : 1 - avance;
        float y = suelo - 16 * dp - altura * (suelo - alto * 0.24f);
        float inclinacion = 0;
        if (volando && avance > 0.02f && avance < 0.97f) inclinacion = despegue ? -12 : 7;
        dibujarCaza(canvas, ancho * 0.45f, y, inclinacion);

        if (terminado) {
            texto.setColor(HUD);
            texto.setTextAlign(Paint.Align.CENTER);
            texto.setTextSize(28 * dp);
            canvas.drawText("MISIÓN CUMPLIDA", ancho / 2, alto / 2, texto);
        }
        if (volando) postInvalidateOnAnimation();
    }

    private void dibujarCielo(Canvas canvas, float ancho, float alto, float suelo) {
        int arriba = Color.parseColor(despegue ? "#0B2A5B" : "#1B1440");
        int abajo = Color.parseColor(despegue ? "#3E8FD0" : "#C0603A");
        relleno.setShader(new LinearGradient(0, 0, 0, suelo, arriba, abajo, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, ancho, suelo, relleno);
        relleno.setShader(null);

        relleno.setColor(Color.argb(60, 255, 255, 255));
        float[][] nubes = {{0.15f, 0.30f}, {0.55f, 0.18f}, {0.85f, 0.48f}, {0.35f, 0.60f}};
        for (float[] nube : nubes) {
            float x = (nube[0] * ancho - recorrido % (ancho + 120 * dp) + ancho + 120 * dp)
                    % (ancho + 120 * dp) - 60 * dp;
            float y = nube[1] * alto;
            canvas.drawOval(x - 34 * dp, y - 8 * dp, x + 34 * dp, y + 8 * dp, relleno);
            canvas.drawCircle(x - 6 * dp, y - 6 * dp, 12 * dp, relleno);
        }

        relleno.setColor(Color.parseColor("#1E2A22"));
        canvas.drawRect(0, suelo, ancho, alto, relleno);
        relleno.setColor(Color.parseColor("#3A3F45"));
        canvas.drawRect(0, suelo, ancho, suelo + 14 * dp, relleno);
        relleno.setColor(Color.WHITE);
        float paso = 44 * dp;
        for (float x = -(recorrido % paso); x < ancho; x += paso) {
            canvas.drawRect(x, suelo + 6 * dp, x + 20 * dp, suelo + 8 * dp, relleno);
        }
    }

    private void dibujarDatos(Canvas canvas, float ancho, float alto) {
        trazo.setColor(HUD);
        texto.setColor(HUD);
        texto.setTextSize(13 * dp);
        texto.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(despegue ? "DESPEGUE" : "ATERRIZAJE", 12 * dp, alto - 14 * dp, texto);
        texto.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.format(Locale.US, "%.1f Hz", hz), ancho - 12 * dp, alto - 14 * dp, texto);

        float inicio = ancho * 0.34f;
        float fin = ancho * 0.66f;
        float barra = alto - 18 * dp;
        canvas.drawRect(inicio, barra - 4 * dp, fin, barra + 4 * dp, trazo);
        relleno.setColor(HUD);
        canvas.drawRect(inicio, barra - 4 * dp, inicio + (fin - inicio) * avance, barra + 4 * dp, relleno);
    }

    static Path silueta(float escala) {
        Path caza = new Path();
        caza.moveTo(CAZA[0][0] * escala, CAZA[0][1] * escala);
        for (int i = 1; i < CAZA.length; i++) {
            caza.lineTo(CAZA[i][0] * escala, CAZA[i][1] * escala);
        }
        caza.close();
        return caza;
    }

    private void dibujarCaza(Canvas canvas, float x, float y, float inclinacion) {
        float escala = 1.5f * dp;
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(inclinacion);
        if (volando) {
            relleno.setColor(Color.parseColor("#FF9A3C"));
            float llama = (13 + 1.5f * (float) Math.sin(SystemClock.uptimeMillis() / 250.0)) * escala;
            Path fuego = new Path();
            fuego.moveTo(-42 * escala, -3 * escala);
            fuego.lineTo(-42 * escala - llama, 0);
            fuego.lineTo(-42 * escala, 3 * escala);
            fuego.close();
            canvas.drawPath(fuego, relleno);
        }
        relleno.setColor(Color.parseColor("#C9D1D9"));
        canvas.drawPath(silueta(escala), relleno);
        relleno.setColor(Color.parseColor("#2E4A62"));
        canvas.drawOval(4 * escala, -9 * escala, 18 * escala, -4 * escala, relleno);
        float onda = 0.5f + 0.5f * (float) Math.sin(2 * Math.PI * fase);
        dibujarLuz(canvas, -11 * escala, 14 * escala, Color.parseColor("#FF4D4D"), onda, escala);
        dibujarLuz(canvas, -35 * escala, -20 * escala, Color.parseColor("#5CFF9D"),
                alterna ? 1 - onda : onda, escala);
        canvas.restore();
    }

    private void dibujarLuz(Canvas canvas, float x, float y, int color, float intensidad, float escala) {
        float fuerza = volando ? brillo / 100f * (0.3f + 0.7f * intensidad) : 0;
        relleno.setColor(color);
        relleno.setAlpha((int) (90 * fuerza));
        canvas.drawCircle(x, y, 6 * escala, relleno);
        relleno.setAlpha(80 + (int) (175 * fuerza));
        canvas.drawCircle(x, y, 2.2f * escala, relleno);
        relleno.setAlpha(255);
    }
}
