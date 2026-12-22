package com.example.filtrosimagen;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_menu);
        findViewById(R.id.botonEjemplo).setOnClickListener(
                v -> startActivity(new Intent(this, ImageFilterDemo.class)));
        findViewById(R.id.botonEjercicio).setOnClickListener(
                v -> startActivity(new Intent(this, MainActivity.class)));
    }
}
