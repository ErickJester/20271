package com.example.cubo3d;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// Menú con las figuras de los ejercicios 1 al 4.
public class MainActivity extends AppCompatActivity {
    static final String[] TITULOS = {
            "Ejercicio 1: Cubo (Java)",
            "Ejercicio 2: Cubo (Kotlin)",
            "Ejercicio 3: Pirámide (Java)",
            "Ejercicio 3: Cono (Java)",
            "Ejercicio 3: Esfera (Java)",
            "Ejercicio 4: Pirámide (Kotlin)",
            "Ejercicio 4: Cono (Kotlin)",
            "Ejercicio 4: Esfera (Kotlin)"};
    static final int[] FIGURA = {0, 0, 1, 2, 3, 1, 2, 3}; // 0 cubo, 1 pirámide, 2 cono, 3 esfera
    static final boolean[] KOTLIN = {false, true, false, false, false, true, true, true};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        LinearLayout lista = findViewById(R.id.lista);
        for (int i = 0; i < TITULOS.length; i++) {
            final int k = i;
            Button bn = new Button(this);
            bn.setText(TITULOS[i]);
            bn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent in = new Intent(MainActivity.this,
                            KOTLIN[k] ? FiguraActivityKt.class : FiguraActivity.class);
                    in.putExtra("figura", FIGURA[k]);
                    in.putExtra("titulo", TITULOS[k]);
                    startActivity(in);
                }
            });
            lista.addView(bn);
        }
    }
}
