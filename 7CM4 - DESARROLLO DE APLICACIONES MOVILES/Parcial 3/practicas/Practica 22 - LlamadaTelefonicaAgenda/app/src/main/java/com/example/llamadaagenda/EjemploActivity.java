package com.example.llamadaagenda;

import android.Manifest;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class EjemploActivity extends AppCompatActivity {

    private static final int TEL_COD = 100;
    private EditText jetcel, jetweb;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_ejemplo);
        jetcel = findViewById(R.id.xetcel);
        jetweb = findViewById(R.id.xetweb);
        findViewById(R.id.xibcel).setOnClickListener(v -> llamar());
        findViewById(R.id.xibweb).setOnClickListener(v -> abrir(
                new Intent(Intent.ACTION_WEB_SEARCH)
                        .putExtra(SearchManager.QUERY, jetweb.getText().toString())));
        findViewById(R.id.xibcam).setOnClickListener(v -> abrir(
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
        findViewById(R.id.textView).setOnClickListener(v ->
                startActivity(new Intent(this, AgendaVozActivity.class)));
    }

    private void llamar() {
        if (jetcel.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Ingresa un número", Toast.LENGTH_SHORT).show();
        } else if (checkSelfPermission(Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, TEL_COD);
        } else {
            abrir(new Intent(Intent.ACTION_CALL,
                    Uri.parse("tel:" + Uri.encode(jetcel.getText().toString().trim()))));
        }
    }

    private void abrir(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "No se pudo completar la acción", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int codigo, @NonNull String[] permisos,
                                           @NonNull int[] resultados) {
        super.onRequestPermissionsResult(codigo, permisos, resultados);
        if (codigo != TEL_COD) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            llamar();
        } else {
            Toast.makeText(this, "Acceso no autorizado", Toast.LENGTH_LONG).show();
        }
    }
}
