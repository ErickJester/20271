package com.example.vozatexto;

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

        agregar(lista, "Voz a texto (Compose)", MainActivity.class);
        agregar(lista, "Voz a texto (Java y XML)", EjemploJavaActivity.class);
        agregar(lista, "Ejemplo 2: mantener el botón", EjemploDosActivity.class);
        setContentView(lista);
    }

    private void agregar(LinearLayout lista, String texto, Class<?> destino) {
        Button boton = new Button(this);
        boton.setText(texto);
        boton.setOnClickListener(v -> startActivity(new Intent(this, destino)));
        lista.addView(boton);
    }
}
