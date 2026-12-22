package com.example.llamadaagenda;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CodigosActivity extends AppCompatActivity {

    private EditText numero;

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
        lista.addView(nombre);

        numero = new EditText(this);
        numero.setHint("Número de teléfono");
        numero.setInputType(InputType.TYPE_CLASS_PHONE);
        lista.addView(numero);

        agregar(lista, "1. Llamada normal", "", true);
        agregar(lista, "2. Ocultar mi número (#31#)", "#31#", true);
        agregar(lista, "3. Ver IMEI (*#06#)", "*#06#", false);
        agregar(lista, "4. Estado de llamada en espera (*#43#)", "*#43#", false);
        agregar(lista, "5. Estado de desvío de llamadas (*#21#)", "*#21#", false);
        setContentView(lista);
    }

    private void agregar(LinearLayout lista, String texto, String codigo, boolean usaNumero) {
        Button boton = new Button(this);
        boton.setText(texto);
        boton.setOnClickListener(v -> {
            String destino = numero.getText().toString().trim();
            if (usaNumero && destino.isEmpty()) {
                Toast.makeText(this, "Ingresa un número", Toast.LENGTH_SHORT).show();
                return;
            }
            marcar(usaNumero ? codigo + destino : codigo);
        });
        lista.addView(boton);
    }

    private void marcar(String cadena) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(cadena))));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No hay marcador disponible", Toast.LENGTH_SHORT).show();
        }
    }
}
