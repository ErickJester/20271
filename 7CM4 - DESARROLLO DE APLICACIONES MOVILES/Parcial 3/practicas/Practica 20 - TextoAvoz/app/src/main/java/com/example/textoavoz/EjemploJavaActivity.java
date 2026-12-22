package com.example.textoavoz;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class EjemploJavaActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    private TextToSpeech textToSpeech;
    private EditText editText;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_ejemplo);
        textToSpeech = new TextToSpeech(this, this);
        editText = findViewById(R.id.xet);
        findViewById(R.id.xbnEspanol).setOnClickListener(v -> speak(new Locale("es", "ES")));
        findViewById(R.id.xbnIngles).setOnClickListener(v -> speak(Locale.ENGLISH));
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) {
            Toast.makeText(this, "No se pudo inicializar el motor de voz", Toast.LENGTH_SHORT).show();
        }
    }

    private void speak(Locale idioma) {
        int disponible = textToSpeech.setLanguage(idioma);
        if (disponible == TextToSpeech.LANG_MISSING_DATA
                || disponible == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(this, "Idioma no disponible", Toast.LENGTH_SHORT).show();
            return;
        }
        textToSpeech.setSpeechRate(1.0f);
        textToSpeech.setPitch(1.0f);
        textToSpeech.speak(editText.getText().toString(), TextToSpeech.QUEUE_FLUSH, null, "ejemplo");
    }

    @Override
    protected void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        super.onDestroy();
    }
}
