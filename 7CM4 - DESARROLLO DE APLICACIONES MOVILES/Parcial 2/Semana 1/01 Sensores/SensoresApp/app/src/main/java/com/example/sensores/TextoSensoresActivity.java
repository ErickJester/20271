package com.example.sensores;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.TextView;

import java.util.List;

// Ejemplo 1 de la guía: lista de texto con todos los sensores del dispositivo.
public class TextoSensoresActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_datos);
        ((TextView) findViewById(R.id.tvTitulo)).setText("Lista de Sensores:");
        TextView jtv = findViewById(R.id.tvDatos);

        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        List<Sensor> l = sm.getSensorList(Sensor.TYPE_ALL);
        int n = l.size();
        jtv.append("Sensores detectados: " + n + "\n");
        for (int i = 0; i < n; i++) {
            Sensor s = l.get(i);
            jtv.append("\nTipo de sensor: " + s.getType() + ", " + s.getName());
            jtv.append("\nProveedor: " + s.getVendor());
            jtv.append("\nPotencia (mA): " + s.getPower());
            jtv.append("\nMáxima resolución: " + s.getResolution());
            jtv.append(", rango: " + s.getMaximumRange() + "\n");
        }
    }
}
