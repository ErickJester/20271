package com.example.myproyecto;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MenuProgramasActivity extends Activity {

    private static final int PERMISO = 1;
    private static final int ELEGIR_MUSICA = 2;

    private final BluetoothManager bluetooth = BluetoothManager.getInstance();
    private AdminSQLiteOpenHelper admin;
    private String alias;
    private Spinner spPrograma, spUnidad, spSonido;
    private EditText etDuracion;
    private SeekBar sbBrillo, sbVolumen, sbTono, sbMusica;
    private Switch swGrafica;
    private TextView tvEstado, tvMusica;
    private RadarView radar;
    private PlanVueloView plan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu_programas);
        ajustarAlTeclado();
        admin = new AdminSQLiteOpenHelper(this);
        alias = getIntent().getStringExtra("ALIAS_USUARIO");

        spPrograma = findViewById(R.id.spPrograma);
        spUnidad = findViewById(R.id.spUnidad);
        spSonido = findViewById(R.id.spSonido);
        etDuracion = findViewById(R.id.etDuracion);
        sbBrillo = findViewById(R.id.sbBrillo);
        sbVolumen = findViewById(R.id.sbVolumen);
        sbTono = findViewById(R.id.sbTono);
        sbMusica = findViewById(R.id.sbMusica);
        swGrafica = findViewById(R.id.swGrafica);
        tvEstado = findViewById(R.id.tvEstado);
        tvMusica = findViewById(R.id.tvMusica);
        radar = findViewById(R.id.radar);
        plan = findViewById(R.id.planVuelo);
        ((TextView) findViewById(R.id.tvBienvenida)).setText("HANGAR · PILOTO " + alias);

        ArrayAdapter<Programa> misiones = new ArrayAdapter<>(this, R.layout.item_mision, Programa.TODOS);
        misiones.setDropDownViewResource(R.layout.item_mision);
        spPrograma.setAdapter(misiones);
        llenar(spUnidad, new String[]{"minutos", "segundos"});
        llenar(spSonido, new String[]{"Turbina (ruido blanco)", "Radar (tono)", "Sin sonido"});

        AdminSQLiteOpenHelper.Ajustes ajustes = admin.leer(alias);
        sbBrillo.setProgress(ajustes.brillo);
        sbVolumen.setProgress(ajustes.volumen);
        sbTono.setProgress(ajustes.tono);
        spPrograma.setSelection("CONCENTRACION".equals(ajustes.programa) ? 1 : 0);
        etDuracion.setText(String.valueOf(Programa.MINUTOS_INICIALES));
        seguirPlan();

        findViewById(R.id.btnConectar).setOnClickListener(v -> elegirDispositivo());
        findViewById(R.id.btnMusica).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("audio/*");
            startActivityForResult(intent, ELEGIR_MUSICA);
        });
        findViewById(R.id.btnQuitarMusica).setOnClickListener(v -> {
            preferencias().edit().remove("musica").apply();
            mostrarMusica();
        });
        findViewById(R.id.btnIniciar).setOnClickListener(v -> iniciar());
        mostrarEnlace(bluetooth.conectado() ? "ESP32 conectado" : "ESP32 sin conexión", bluetooth.conectado());
        mostrarMusica();
    }

    private void ajustarAlTeclado() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        ViewGroup contenido = findViewById(android.R.id.content);
        contenido.getChildAt(0).setOnApplyWindowInsetsListener((vista, insets) -> {
            Insets margen = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            vista.setPadding(margen.left, margen.top, margen.right, margen.bottom);
            if (insets.isVisible(WindowInsets.Type.ime()) && etDuracion.hasFocus()) {
                vista.post(() -> etDuracion.requestRectangleOnScreen(
                        new Rect(0, 0, etDuracion.getWidth(), etDuracion.getHeight())));
            }
            return WindowInsets.CONSUMED;
        });
    }

    private void seguirPlan() {
        AdapterView.OnItemSelectedListener alElegir = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> lista, View vista, int posicion, long id) {
                actualizarPlan();
            }

            @Override
            public void onNothingSelected(AdapterView<?> lista) {
            }
        };
        spPrograma.setOnItemSelectedListener(alElegir);
        spUnidad.setOnItemSelectedListener(alElegir);
        etDuracion.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence texto, int inicio, int cuenta, int despues) {
            }

            @Override
            public void onTextChanged(CharSequence texto, int inicio, int antes, int cuenta) {
            }

            @Override
            public void afterTextChanged(Editable texto) {
                actualizarPlan();
            }
        });
        actualizarPlan();
    }

    private void actualizarPlan() {
        String tiempo = etDuracion.getText().toString();
        String unidad = spUnidad.getSelectedItemPosition() == 1 ? " s" : " min";
        plan.mostrar((Programa) spPrograma.getSelectedItem(), tiempo.isEmpty() ? "--" : tiempo + unidad);
    }

    private void mostrarEnlace(String estado, boolean enlazado) {
        tvEstado.setText(estado);
        radar.setEnlazado(enlazado);
    }

    private <T> void llenar(Spinner spinner, T[] opciones) {
        ArrayAdapter<T> adaptador = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opciones);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adaptador);
    }

    private SharedPreferences preferencias() {
        return getSharedPreferences("relax", MODE_PRIVATE);
    }

    private void mostrarMusica() {
        String uri = preferencias().getString("musica", null);
        tvMusica.setText(uri == null ? "Sin música seleccionada" : preferencias().getString("nombreMusica", "Música seleccionada"));
    }

    private void elegirDispositivo() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, PERMISO);
            return;
        }
        mostrarDispositivos();
    }

    @SuppressLint("MissingPermission")
    private void mostrarDispositivos() {
        List<BluetoothDevice> lista = bluetooth.vinculados();
        if (lista.isEmpty()) {
            avisar("Enciende el Bluetooth y vincula el ESP32 en los ajustes");
            return;
        }
        String[] nombres = new String[lista.size()];
        for (int i = 0; i < nombres.length; i++) {
            nombres[i] = lista.get(i).getName() + "\n" + lista.get(i).getAddress();
        }
        new AlertDialog.Builder(this)
                .setTitle("Elige el ESP32")
                .setItems(nombres, (dialogo, cual) -> conectar(lista.get(cual)))
                .show();
    }

    private void conectar(BluetoothDevice device) {
        mostrarEnlace("Conectando...", false);
        bluetooth.conectar(device, new BluetoothManager.ConnectionCallback() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> mostrarEnlace("ESP32 conectado", true));
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> mostrarEnlace("No se pudo conectar", false));
            }
        });
    }

    private void iniciar() {
        int duracion;
        try {
            duracion = Integer.parseInt(etDuracion.getText().toString());
        } catch (NumberFormatException e) {
            duracion = 0;
        }
        if (duracion <= 0) {
            avisar("Escribe un tiempo mayor que cero");
            return;
        }
        boolean enSegundos = spUnidad.getSelectedItemPosition() == 1;
        Programa programa = (Programa) spPrograma.getSelectedItem();

        AdminSQLiteOpenHelper.Ajustes ajustes = new AdminSQLiteOpenHelper.Ajustes();
        ajustes.brillo = sbBrillo.getProgress();
        ajustes.volumen = sbVolumen.getProgress();
        ajustes.tono = sbTono.getProgress();
        ajustes.programa = programa.clave;
        admin.guardar(alias, ajustes);

        if (!bluetooth.conectado()) avisar("Sin ESP32: solo habrá sonido y gráfica");

        startActivity(new Intent(this, EjecucionActivity.class)
                .putExtra("programa", programa.clave)
                .putExtra("segundos", enSegundos ? duracion : duracion * 60)
                .putExtra("enSegundos", enSegundos)
                .putExtra("brillo", ajustes.brillo)
                .putExtra("sonido", spSonido.getSelectedItemPosition())
                .putExtra("volumen", ajustes.volumen)
                .putExtra("tono", ajustes.tono)
                .putExtra("musica", preferencias().getString("musica", null))
                .putExtra("volumenMusica", sbMusica.getProgress())
                .putExtra("grafica", swGrafica.isChecked()));
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent datos) {
        super.onActivityResult(codigo, resultado, datos);
        if (codigo != ELEGIR_MUSICA || resultado != RESULT_OK || datos == null || datos.getData() == null) return;
        Uri uri = datos.getData();
        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        preferencias().edit()
                .putString("musica", uri.toString())
                .putString("nombreMusica", uri.getLastPathSegment())
                .apply();
        mostrarMusica();
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(codigo, permisos, resultados);
        if (codigo != PERMISO) return;
        if (resultados.length > 0 && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            mostrarDispositivos();
        } else {
            avisar("Se necesita el permiso de Bluetooth");
        }
    }

    private void avisar(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        admin.close();
        super.onDestroy();
    }
}
