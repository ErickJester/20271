package com.example.sensores;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Ejercicio 1: el Ejemplo 1 convertido en una aplicación gráfica con ListView.
public class ListaSensoresActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_lista_sensores);

        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        final List<Sensor> sensores = sm.getSensorList(Sensor.TYPE_ALL);
        ((TextView) findViewById(R.id.tvConteo)).setText("Sensores detectados: " + sensores.size());

        // Cada fila es un mapa con dos textos: el nombre arriba y los detalles abajo.
        List<Map<String, String>> filas = new ArrayList<>();
        for (Sensor s : sensores) {
            Map<String, String> fila = new HashMap<>();
            fila.put("nombre", s.getName());
            fila.put("detalle", "Tipo " + s.getType() + "  |  " + s.getVendor()
                    + "\nPotencia: " + s.getPower() + " mA  |  Resolución: " + s.getResolution()
                    + "  |  Rango: " + s.getMaximumRange());
            filas.add(fila);
        }
        ListView lv = findViewById(R.id.lvSensores);
        lv.setAdapter(new SimpleAdapter(this, filas, android.R.layout.simple_list_item_2,
                new String[]{"nombre", "detalle"}, new int[]{android.R.id.text1, android.R.id.text2}));
        lv.setOnItemClickListener((av, v, i, id) ->
                Toast.makeText(this, "Seleccionado: " + sensores.get(i).getName(), Toast.LENGTH_SHORT).show());
    }
}
