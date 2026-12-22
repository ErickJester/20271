package com.example.sensores;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import com.example.sensores.kt.AcelerometroKtActivity;
import com.example.sensores.kt.ListaSensoresKtActivity;
import com.example.sensores.kt.MagneticoKtActivity;

// Menú con el ejemplo y los ejercicios de la guía "La clase Sensor", en Java y en Kotlin.
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        abre(R.id.btnTexto, TextoSensoresActivity.class);
        abre(R.id.btnLista, ListaSensoresActivity.class);
        abre(R.id.btnAcel, AcelerometroActivity.class);
        abre(R.id.btnMag, MagneticoActivity.class);
        abre(R.id.btnListaKt, ListaSensoresKtActivity.class);
        abre(R.id.btnAcelKt, AcelerometroKtActivity.class);
        abre(R.id.btnMagKt, MagneticoKtActivity.class);
    }

    private void abre(int idBoton, Class<?> destino) {
        findViewById(idBoton).setOnClickListener(v -> startActivity(new Intent(this, destino)));
    }
}
