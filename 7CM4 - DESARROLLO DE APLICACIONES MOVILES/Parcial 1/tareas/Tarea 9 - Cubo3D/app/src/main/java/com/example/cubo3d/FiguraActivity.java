package com.example.cubo3d;

import android.app.Activity;
import android.os.Bundle;

// Muestra la figura 3D (cubo, pirámide, cono o esfera) en Java.
public class FiguraActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int figura = getIntent().getIntExtra("figura", 0);
        String titulo = getIntent().getStringExtra("titulo");
        setContentView(new Perspectiva(this, figura, titulo));
    }
}
