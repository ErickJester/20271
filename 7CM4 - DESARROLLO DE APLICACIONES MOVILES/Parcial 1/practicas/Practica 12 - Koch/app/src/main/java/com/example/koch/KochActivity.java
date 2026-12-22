package com.example.koch;

import android.app.Activity;
import android.os.Bundle;

public class KochActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int nivel = getIntent().getIntExtra("nivel", 1);
        int color = getIntent().getIntExtra("color", 0xFF000000);
        setContentView(new K(this, nivel, color));
    }
}
