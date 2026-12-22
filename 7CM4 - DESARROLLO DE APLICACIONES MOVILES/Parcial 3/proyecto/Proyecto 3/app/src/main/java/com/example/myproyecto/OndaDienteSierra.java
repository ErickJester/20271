package com.example.myproyecto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

public class OndaDienteSierra extends View {

    private static final float Y_MAX = 32f;
    private final Paint linea = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Programa programa = Programa.TODOS[0];
    private float duracion = 30;
    private String unidad = "min";
    private float avance;

    public OndaDienteSierra(Context context, AttributeSet attrs) {
        super(context, attrs);
        texto.setColor(Color.parseColor("#AEB3D9"));
        texto.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
    }

    public void configurar(Programa programa, int segundos, boolean enSegundos) {
        this.programa = programa;
        this.duracion = enSegundos ? segundos : segundos / 60f;
        this.unidad = enSegundos ? "s" : "min";
        this.avance = 0;
        invalidate();
    }

    public void avanzar(float avance) {
        this.avance = Math.max(0, Math.min(1, avance));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float margen = texto.getTextSize() * 3;
        float ancho = getWidth() - margen * 1.5f;
        float alto = getHeight() - margen * 2;

        linea.setStyle(Paint.Style.STROKE);
        linea.setStrokeWidth(1);
        linea.setColor(Color.parseColor("#323861"));
        for (int hz = 0; hz <= Y_MAX; hz += 8) {
            float y = margen + alto - hz / Y_MAX * alto;
            canvas.drawLine(margen, y, margen + ancho, y, linea);
            texto.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(String.valueOf(hz), margen - 8, y + texto.getTextSize() / 3, texto);
        }
        texto.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i <= 4; i++) {
            float x = margen + ancho * i / 4;
            canvas.drawLine(x, margen, x, margen + alto, linea);
            canvas.drawText(String.format(Locale.US, "%.0f", duracion * i / 4), x,
                    margen + alto + texto.getTextSize() * 1.4f, texto);
        }
        canvas.drawText("Frecuencia (Hz) contra tiempo (" + unidad + ")", getWidth() / 2f, margen * 0.6f, texto);

        Path completo = new Path();
        Path recorrido = new Path();
        for (int i = 0; i <= 600; i++) {
            float parte = i / 600f;
            float x = margen + ancho * parte;
            float y = margen + alto - programa.hzEn(parte) / Y_MAX * alto;
            if (i == 0) {
                completo.moveTo(x, y);
                recorrido.moveTo(x, y);
            } else {
                completo.lineTo(x, y);
                if (parte <= avance) recorrido.lineTo(x, y);
            }
        }
        linea.setStrokeWidth(3);
        linea.setColor(Color.parseColor("#5A5F8F"));
        canvas.drawPath(completo, linea);
        linea.setStrokeWidth(6);
        linea.setColor(Color.parseColor("#4DD0E1"));
        canvas.drawPath(recorrido, linea);
        linea.setStyle(Paint.Style.FILL);
        float antes = Math.max(0, avance - 0.02f);
        float despues = Math.min(1, avance + 0.02f);
        float dx = ancho * (despues - antes);
        float dy = -(programa.hzEn(despues) - programa.hzEn(antes)) / Y_MAX * alto;
        dibujarAvion(canvas, margen + ancho * avance,
                margen + alto - programa.hzEn(avance) / Y_MAX * alto,
                (float) Math.toDegrees(Math.atan2(dy, dx)));
    }

    private void dibujarAvion(Canvas canvas, float x, float y, float grados) {
        float[][] silueta = {
                {16, 0}, {8, -2.5f}, {2, -3}, {-6, -13}, {-9, -13}, {-6, -3},
                {-11, -3}, {-15, -8}, {-17, -8}, {-15, -2}, {-18, -1.5f},
                {-18, 1.5f}, {-15, 2}, {-17, 8}, {-15, 8}, {-11, 3}, {-6, 3},
                {-9, 13}, {-6, 13}, {2, 3}, {8, 2.5f}};
        float escala = 1.3f * getResources().getDisplayMetrics().density;
        Path avion = new Path();
        avion.moveTo(silueta[0][0] * escala, silueta[0][1] * escala);
        for (int i = 1; i < silueta.length; i++) {
            avion.lineTo(silueta[i][0] * escala, silueta[i][1] * escala);
        }
        avion.close();
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(grados);
        linea.setStyle(Paint.Style.FILL);
        linea.setColor(Color.WHITE);
        canvas.drawPath(avion, linea);
        canvas.restore();
    }
}
