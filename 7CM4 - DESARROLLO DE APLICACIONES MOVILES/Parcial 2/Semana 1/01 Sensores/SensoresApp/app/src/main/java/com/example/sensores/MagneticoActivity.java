package com.example.sensores;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import java.util.Locale;

// Valores del sensor de campo magnético. Mismas correcciones que en el acelerómetro:
// una sola tarea de refresco, Handler en lugar de AsyncTask y listener quitado en onPause.
public class MagneticoActivity extends Activity implements SensorEventListener {
    private SensorManager sm;
    private Sensor s;
    private double x, y, z, a, bM;
    private int n;
    private final double mfeM = SensorManager.MAGNETIC_FIELD_EARTH_MAX;
    private final double mfem = SensorManager.MAGNETIC_FIELD_EARTH_MIN;
    private TextView tv;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable refresco = new Runnable() {
        @Override
        public void run() {
            n++;
            tv.setText(String.format(Locale.US,
                    "B en X: %.2f µT%nB en Y: %.2f µT%nB en Z: %.2f µT%n%nB módulo: %.2f µT%n"
                            + "Campo máximo: %.2f µT%n%nCampo de la Tierra mínimo y máximo:%n%.1f µT - %.1f µT%n%nActualizaciones: %d (cada 200 ms)",
                    x, y, z, a, bM, mfem, mfeM, n));
            h.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_datos);
        ((TextView) findViewById(R.id.tvTitulo)).setText("*** Sensor Magnético ***");
        tv = findViewById(R.id.tvDatos);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        s = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (s == null) {
            tv.setText("Este dispositivo no tiene sensor de campo magnético.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (s != null) {
            sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
            h.post(refresco);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);
        h.removeCallbacks(refresco);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        x = e.values[0];
        y = e.values[1];
        z = e.values[2];
        a = Math.sqrt(x * x + y * y + z * z);
        if (a > bM) bM = a;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
