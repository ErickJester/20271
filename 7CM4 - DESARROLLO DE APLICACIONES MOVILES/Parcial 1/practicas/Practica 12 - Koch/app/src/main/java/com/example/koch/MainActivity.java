package com.example.koch;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

// Pide el número de iteraciones (1 a 6) y el color, y abre la figura de Koch.
public class MainActivity extends Activity {
    static final String[] NOMBRES = {"Negro", "Rojo", "Azul", "Verde", "Naranja", "Morado"};
    static final int[] COLORES = {0xFF000000, 0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFB8C00, 0xFF8E24AA};

    EditText et;
    Spinner sp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        et = (EditText) findViewById(R.id.xet_iter);
        sp = (Spinner) findViewById(R.id.xsp_color);
        ArrayAdapter<String> aa = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, NOMBRES);
        aa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(aa);
        findViewById(R.id.xbn_dibujar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = et.getText().toString().trim();
                int n = s.isEmpty() ? 0 : Integer.parseInt(s);
                if (n < 1 || n > 6) {
                    Toast.makeText(MainActivity.this, "Escribe un número de 1 a 6",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent i = new Intent(MainActivity.this, KochActivity.class);
                i.putExtra("nivel", n);
                i.putExtra("color", COLORES[sp.getSelectedItemPosition()]);
                startActivity(i);
            }
        });
    }
}
