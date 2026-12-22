package com.example.vozatexto;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class EjemploDosActivity extends AppCompatActivity {

    private static final int PERMISSION_RECORD_AUDIO_REQUEST = 1;
    private SpeechRecognizer sr;
    private EditText jet;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_ejemplo_dos);
        if (!permitido()) {
            pedirPermiso();
        }
        jet = findViewById(R.id.xet);
        ImageButton jib = findViewById(R.id.xib);
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag());

        sr.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle bundle) {
            }

            @Override
            public void onBeginningOfSpeech() {
                jet.setText("");
                jet.setHint("Escuchando...");
            }

            @Override
            public void onResults(Bundle bundle) {
                ArrayList<String> data =
                        bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (data != null && !data.isEmpty()) {
                    jet.setText(data.get(0));
                }
            }

            @Override
            public void onPartialResults(Bundle bundle) {
            }

            @Override
            public void onEvent(int i, Bundle bundle) {
            }

            @Override
            public void onRmsChanged(float v) {
            }

            @Override
            public void onBufferReceived(byte[] bytes) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int i) {
                jet.setHint("No se entendió, repite");
            }
        });

        jib.setOnTouchListener((view, evento) -> {
            if (evento.getAction() == MotionEvent.ACTION_DOWN) {
                if (permitido()) {
                    sr.startListening(intent);
                } else {
                    pedirPermiso();
                }
            }
            if (evento.getAction() == MotionEvent.ACTION_UP) {
                sr.stopListening();
            }
            return false;
        });
    }

    @Override
    protected void onDestroy() {
        sr.destroy();
        super.onDestroy();
    }

    private boolean permitido() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void pedirPermiso() {
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},
                PERMISSION_RECORD_AUDIO_REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_RECORD_AUDIO_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permiso Habilitado", Toast.LENGTH_SHORT).show();
        }
    }
}
