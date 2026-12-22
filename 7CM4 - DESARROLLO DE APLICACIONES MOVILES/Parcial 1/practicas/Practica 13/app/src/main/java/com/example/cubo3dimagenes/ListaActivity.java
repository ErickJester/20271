package com.example.cubo3dimagenes;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

// Ejercicio 3: lista con los seis nombres de las imágenes del cubo.
public class ListaActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int cara = getIntent().getIntExtra("cara", 0);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setFitsSystemWindows(true);

        // Encabezado con el nombre del alumno (visible en cada captura)
        TextView nombre = new TextView(this);
        nombre.setText("Angel Frausto Robles");
        nombre.setTextSize(18);
        nombre.setTypeface(null, android.graphics.Typeface.BOLD);
        nombre.setGravity(android.view.Gravity.CENTER);
        nombre.setPadding(0, 16, 0, 16);
        ll.addView(nombre);

        TextView tv = new TextView(this);
        tv.setText("Cara seleccionada: " + MiCubo.NOMBRES[cara]);
        tv.setTextSize(18);
        tv.setPadding(24, 16, 24, 16);
        ll.addView(tv);

        ListView lv = new ListView(this);
        lv.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, MiCubo.NOMBRES));
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int i, long l) {
                Toast.makeText(ListaActivity.this, "Imagen: " + MiCubo.NOMBRES[i],
                        Toast.LENGTH_SHORT).show();
            }
        });
        ll.addView(lv);
        setContentView(ll);
    }
}
