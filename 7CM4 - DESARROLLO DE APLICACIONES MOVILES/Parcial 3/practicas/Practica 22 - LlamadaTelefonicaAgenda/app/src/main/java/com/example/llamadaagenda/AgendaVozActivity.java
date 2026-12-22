package com.example.llamadaagenda;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AgendaVozActivity extends AppCompatActivity {

    private static final int VOZ = 1;
    private static final int PERMISO = 2;
    private AgendaBD bd;
    private EditText nombre, telefono;
    private ListView lista;
    private String pendiente;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_agenda);
        bd = new AgendaBD(this);
        nombre = findViewById(R.id.xetNombre);
        telefono = findViewById(R.id.xetTelefono);
        lista = findViewById(R.id.xlista);

        findViewById(R.id.xbGuardar).setOnClickListener(v -> guardar());
        findViewById(R.id.xbVoz).setOnClickListener(v -> escuchar());
        lista.setOnItemClickListener((parent, view, posicion, id) ->
                llamar(((AgendaBD.Contacto) parent.getItemAtPosition(posicion)).telefono));
        lista.setOnItemLongClickListener((parent, view, posicion, id) -> {
            AgendaBD.Contacto contacto = (AgendaBD.Contacto) parent.getItemAtPosition(posicion);
            new AlertDialog.Builder(this)
                    .setMessage("¿Borrar a " + contacto.nombre + "?")
                    .setPositiveButton("Borrar", (d, w) -> {
                        bd.borrar(contacto.nombre);
                        mostrar();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            return true;
        });
        mostrar();
    }

    private void mostrar() {
        List<AgendaBD.Contacto> contactos = bd.todos();
        lista.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, contactos));
    }

    private void guardar() {
        String n = nombre.getText().toString().trim();
        String t = telefono.getText().toString().trim();
        if (n.isEmpty() || t.isEmpty()) {
            avisar("Escribe nombre y teléfono");
            return;
        }
        bd.guardar(n, t);
        nombre.setText("");
        telefono.setText("");
        mostrar();
    }

    private void escuchar() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Di: llamar a y el nombre");
        try {
            startActivityForResult(intent, VOZ);
        } catch (ActivityNotFoundException e) {
            avisar("El dispositivo no permite la entrada de voz");
        }
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent datos) {
        super.onActivityResult(codigo, resultado, datos);
        if (codigo != VOZ || resultado != RESULT_OK || datos == null) return;
        ArrayList<String> frases = datos.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (frases == null || frases.isEmpty()) return;
        AgendaBD.Contacto contacto = bd.buscar(frases.get(0));
        if (contacto == null) {
            avisar("No encontré a nadie con: " + frases.get(0));
        } else {
            llamar(contacto.telefono);
        }
    }

    private void llamar(String numero) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendiente = numero;
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, PERMISO);
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(numero))));
        } catch (ActivityNotFoundException | SecurityException e) {
            avisar("No se pudo llamar");
        }
    }

    @Override
    public void onRequestPermissionsResult(int codigo, @NonNull String[] permisos,
                                           @NonNull int[] resultados) {
        super.onRequestPermissionsResult(codigo, permisos, resultados);
        if (codigo != PERMISO) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED
                && pendiente != null) {
            llamar(pendiente);
        } else {
            avisar("Acceso no autorizado");
        }
        pendiente = null;
    }

    private void avisar(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        bd.close();
        super.onDestroy();
    }
}
