package com.example.cubo3dimagenes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private GLSurfaceView glsv;
    private Renderizador rend;
    private float ultX, ultY, iniX, iniY;
    private boolean arrastro;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        rend = new Renderizador(this);
        glsv = new GLSurfaceView(this);
        glsv.setRenderer(rend);
        // Solo se redibuja cuando cambia el ángulo (el cubo ya no gira solo).
        glsv.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        glsv.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        ultX = iniX = e.getX();
                        ultY = iniY = e.getY();
                        arrastro = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        // Ejercicio 2: girar el cubo manualmente arrastrando el dedo
                        rend.angY += (e.getX() - ultX) * 0.5f;
                        rend.angX += (e.getY() - ultY) * 0.5f;
                        ultX = e.getX();
                        ultY = e.getY();
                        if (Math.abs(e.getX() - iniX) > 20 || Math.abs(e.getY() - iniY) > 20)
                            arrastro = true;
                        glsv.requestRender();
                        return true;
                    case MotionEvent.ACTION_UP:
                        // Ejercicio 3: un toque (sin arrastrar) selecciona una cara
                        if (!arrastro) {
                            int cara = caraTocada(e.getX(), e.getY());
                            if (cara >= 0) {
                                Intent i = new Intent(MainActivity.this, ListaActivity.class);
                                i.putExtra("cara", cara);
                                startActivity(i);
                            }
                        }
                        return true;
                }
                return false;
            }
        });

        // Encabezado con el nombre del alumno (visible en cada captura)
        TextView tv = new TextView(this);
        tv.setText("Angel Frausto Robles");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(18);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 16, 0, 16);

        FrameLayout fl = new FrameLayout(this);
        fl.setBackgroundColor(Color.BLACK);
        fl.setFitsSystemWindows(true);
        fl.addView(glsv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        fl.addView(tv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP));
        setContentView(fl);
    }

    // ---- Ejercicio 3: saber qué cara del cubo se tocó (rayo contra el cubo [-1,1]^3) ----

    private static float[] rotX(float[] v, double grados) {
        double c = Math.cos(Math.toRadians(grados)), s = Math.sin(Math.toRadians(grados));
        return new float[]{v[0], (float) (v[1] * c - v[2] * s), (float) (v[1] * s + v[2] * c)};
    }

    private static float[] rotY(float[] v, double grados) {
        double c = Math.cos(Math.toRadians(grados)), s = Math.sin(Math.toRadians(grados));
        return new float[]{(float) (v[0] * c + v[2] * s), v[1], (float) (-v[0] * s + v[2] * c)};
    }

    // Devuelve el índice de la imagen de la cara tocada, o -1 si el toque no da en el cubo.
    private int caraTocada(float px, float py) {
        float w = glsv.getWidth(), h = glsv.getHeight();
        float nx = 2f * px / w - 1f, ny = 1f - 2f * py / h;
        double tanF = Math.tan(Math.toRadians(22.5));
        // Rayo en coordenadas del ojo: sale del origen hacia (x, y, -1)
        float[] d = {(float) (nx * tanF * (w / h)), (float) (ny * tanF), -1f};
        float[] o = {0f, 0f, 8.5f};
        // Al sistema del cubo: se deshacen las rotaciones (primero X, luego Y)
        o = rotY(rotX(o, -rend.angX), -rend.angY);
        d = rotY(rotX(d, -rend.angX), -rend.angY);

        float tEnt = -1e9f, tSal = 1e9f;
        int eje = -1;
        float signo = 0;
        for (int a = 0; a < 3; a++) {
            if (Math.abs(d[a]) < 1e-6f) {
                if (Math.abs(o[a]) > 1f) return -1;
                continue;
            }
            float t1 = (-1f - o[a]) / d[a], t2 = (1f - o[a]) / d[a];
            float tmin = Math.min(t1, t2), tmax = Math.max(t1, t2);
            if (tmin > tEnt) {
                tEnt = tmin;
                eje = a;
                signo = d[a] > 0 ? -1f : 1f; // cara por la que entra el rayo
            }
            tSal = Math.min(tSal, tmax);
        }
        if (eje < 0 || tEnt > tSal || tSal < 0) return -1;
        // +Z=escom, -X=ipn, -Z=f18, +X=f15, +Y=mexico, -Y=marte (como los dibuja MiCubo)
        if (eje == 2) return signo > 0 ? 0 : 2;
        if (eje == 0) return signo > 0 ? 3 : 1;
        return signo > 0 ? 4 : 5;
    }

    @Override
    protected void onPause() {
        super.onPause();
        glsv.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        glsv.onResume();
    }
}
