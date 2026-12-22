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

// Valores del acelerómetro. Cambios respecto a la guía: se usa Handler en lugar de AsyncTask (obsoleto),
// el listener se registra en onResume y se quita en onPause, y se avisa si no hay sensor.
public class AcelerometroActivity extends Activity implements SensorEventListener {
    private SensorManager sm;
    private Sensor s;
    private double x, y, z, a, m;
    private int n;
    private final double g = SensorManager.STANDARD_GRAVITY;
    private TextView tv;
    private final Handler h = new Handler(Looper.getMainLooper());

    // Se ejecuta cada 100 ms y escribe los últimos valores recibidos.
    private final Runnable refresco = new Runnable() {
        @Override
        public void run() {
            n++;
            tv.setText(String.format(Locale.US,
                    "En X: %.3f m/s²%nEn Y: %.3f m/s²%nEn Z: %.3f m/s²%n%nMódulo (|A|): %.3f m/s²%n"
                            + "Aceleración máxima: %.3f m/s²%nGravedad estándar: %.5f m/s²%n%nActualizaciones: %d (cada 100 ms)",
                    x, y, z, a, m, g, n));
            h.postDelayed(this, 100);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_datos);
        ((TextView) findViewById(R.id.tvTitulo)).setText("*** Acelerómetro ***");
        tv = findViewById(R.id.tvDatos);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null) {
            tv.setText("Este dispositivo no tiene acelerómetro.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (s != null) {
            sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
            h.post(refresco);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);   // si no se quita, el sensor sigue gastando batería
        h.removeCallbacks(refresco);
    }

    @Override
    public void onSensorChanged(SensorEvent se) {
        x = se.values[0];
        y = se.values[1];
        z = se.values[2];
        a = Math.sqrt(x * x + y * y + z * z);
        if (a > m) m = a;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
