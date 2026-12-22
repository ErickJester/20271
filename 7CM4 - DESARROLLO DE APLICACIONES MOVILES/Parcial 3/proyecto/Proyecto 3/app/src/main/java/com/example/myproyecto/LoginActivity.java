package com.example.myproyecto;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Toast;

public class LoginActivity extends Activity {

    private EditText etAlias, etPassword;
    private AdminSQLiteOpenHelper admin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        ajustarAlTeclado();
        admin = new AdminSQLiteOpenHelper(this);
        etAlias = findViewById(R.id.etAlias);
        etPassword = findViewById(R.id.etPassword);
        findViewById(R.id.btnIngresar).setOnClickListener(v -> ingresar());
        findViewById(R.id.btnRegistrar).setOnClickListener(v -> registrar());
    }

    private void ajustarAlTeclado() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        ViewGroup contenido = findViewById(android.R.id.content);
        ScrollView pantalla = (ScrollView) contenido.getChildAt(0);
        pantalla.setOnApplyWindowInsetsListener((vista, insets) -> {
            Insets margen = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            vista.setPadding(margen.left, margen.top, margen.right, margen.bottom);
            if (insets.isVisible(WindowInsets.Type.ime())) {
                vista.post(() -> pantalla.smoothScrollTo(0, pantalla.getChildAt(0).getHeight()));
            }
            return WindowInsets.CONSUMED;
        });
    }

    private boolean faltanDatos() {
        if (etAlias.getText().toString().trim().isEmpty() || etPassword.getText().toString().isEmpty()) {
            avisar("Debes ingresar usuario y contraseña");
            return true;
        }
        return false;
    }

    private void registrar() {
        if (faltanDatos()) return;
        if (admin.registrar(etAlias.getText().toString().trim(), etPassword.getText().toString())) {
            avisar("Usuario registrado. Ya puedes ingresar");
        } else {
            avisar("Ese usuario ya existe");
        }
    }

    private void ingresar() {
        if (faltanDatos()) return;
        String alias = etAlias.getText().toString().trim();
        if (!admin.validar(alias, etPassword.getText().toString())) {
            avisar("Usuario o contraseña incorrectos");
            return;
        }
        Intent intent = new Intent(this, MenuProgramasActivity.class);
        intent.putExtra("ALIAS_USUARIO", alias);
        startActivity(intent);
        finish();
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
