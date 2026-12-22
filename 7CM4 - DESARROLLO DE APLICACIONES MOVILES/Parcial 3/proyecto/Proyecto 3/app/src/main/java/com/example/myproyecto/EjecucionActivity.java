package com.example.myproyecto;

import android.app.Activity;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.Locale;

public class EjecucionActivity extends Activity {

    private final BluetoothManager bluetooth = BluetoothManager.getInstance();
    private final GeneradorSonido sonido = new GeneradorSonido();
    private CountDownTimer reloj;
    private MediaPlayer musica;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ejecucion);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Programa programa = Programa.buscar(getIntent().getStringExtra("programa"));
        int segundos = getIntent().getIntExtra("segundos", 60);
        boolean enSegundos = getIntent().getBooleanExtra("enSegundos", false);
        int brillo = getIntent().getIntExtra("brillo", 60);

        TextView nombre = findViewById(R.id.tvNombreTerapia);
        TextView tiempo = findViewById(R.id.tvReloj);
        TextView frecuencia = findViewById(R.id.tvFrecuencia);
        OndaDienteSierra grafica = findViewById(R.id.miGraficaVisual);
        CabinaView cabina = findViewById(R.id.cabina);
        cabina.iniciar(programa, brillo);
        nombre.setText(programa.nombre);
        grafica.configurar(programa, segundos, enSegundos);
        if (!getIntent().getBooleanExtra("grafica", true)) grafica.setVisibility(View.GONE);
        findViewById(R.id.btnDetener).setOnClickListener(v -> finish());

        sonido.iniciar(getIntent().getIntExtra("sonido", GeneradorSonido.RUIDO),
                getIntent().getIntExtra("volumen", 50),
                getIntent().getIntExtra("tono", 50));
        iniciarMusica(getIntent().getStringExtra("musica"), getIntent().getIntExtra("volumenMusica", 50));

        long total = segundos * 1000L;
        reloj = new CountDownTimer(total, 200) {
            private int ultimoSegundo = -1;

            @Override
            public void onTick(long falta) {
                float avance = 1f - (float) falta / total;
                float hz = programa.hzEn(avance);
                int restan = (int) Math.ceil(falta / 1000.0);
                tiempo.setText(String.format(Locale.US, "%02d:%02d", restan / 60, restan % 60));
                frecuencia.setText(String.format(Locale.US, "%.1f Hz", hz));
                grafica.avanzar(avance);
                cabina.actualizar(avance, hz);
                if (restan != ultimoSegundo) {
                    ultimoSegundo = restan;
                    bluetooth.enviar(String.format(Locale.US, "L,%d,%.1f,%d\n",
                            brillo, hz, programa.alterna ? 1 : 0));
                }
            }

            @Override
            public void onFinish() {
                tiempo.setText("00:00");
                nombre.setText("Misión cumplida");
                grafica.avanzar(1f);
                cabina.terminar();
                apagar();
            }
        }.start();
    }

    private void iniciarMusica(String uri, int volumen) {
        if (uri == null) return;
        musica = new MediaPlayer();
        try {
            musica.setDataSource(this, Uri.parse(uri));
            musica.setLooping(true);
            musica.setVolume(volumen / 100f, volumen / 100f);
            musica.prepare();
            musica.start();
        } catch (IOException | SecurityException e) {
            Toast.makeText(this, "No se pudo abrir la música", Toast.LENGTH_SHORT).show();
        }
    }

    private void apagar() {
        bluetooth.enviar("S\n");
        sonido.detener();
        if (musica != null) {
            musica.release();
            musica = null;
        }
    }

    @Override
    protected void onDestroy() {
        if (reloj != null) reloj.cancel();
        apagar();
        super.onDestroy();
    }
}
