package com.example.llamadaagenda;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setFitsSystemWindows(true);
        lista.setPadding(40, 120, 40, 40);

        TextView nombre = new TextView(this);
        nombre.setText("Angel Frausto Robles");
        nombre.setTextSize(20);
        nombre.setGravity(Gravity.CENTER);
        nombre.setPadding(0, 0, 0, 40);
        lista.addView(nombre);

        agregar(lista, "Ejemplo (Java y XML)", EjemploActivity.class);
        agregar(lista, "Ejercicio 1: agenda y llamada por voz", AgendaVozActivity.class);
        agregar(lista, "Ejercicio 2: cinco llamadas con código", CodigosActivity.class);
        agregar(lista, "Ejercicio 3: versión Compose", ComposeActivity.class);
        setContentView(lista);
    }

    private void agregar(LinearLayout lista, String texto, Class<?> destino) {
        Button boton = new Button(this);
        boton.setText(texto);
        boton.setOnClickListener(v -> startActivity(new Intent(this, destino)));
        lista.addView(boton);
    }
}
