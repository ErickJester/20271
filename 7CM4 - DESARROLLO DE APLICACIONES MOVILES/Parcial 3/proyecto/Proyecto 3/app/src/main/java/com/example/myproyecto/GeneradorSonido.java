package com.example.myproyecto;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

public class GeneradorSonido {

    public static final int RUIDO = 0;
    public static final int TONO = 1;
    public static final int SILENCIO = 2;

    private static final int MUESTRAS = 44100;
    private volatile boolean activo;
    private Thread hilo;

    public void iniciar(int tipo, int volumen, int altura) {
        detener();
        if (tipo == SILENCIO) return;
        activo = true;
        hilo = new Thread(() -> reproducir(tipo, volumen / 100f, altura / 100f));
        hilo.start();
    }

    private void reproducir(int tipo, float volumen, float altura) {
        int minimo = AudioTrack.getMinBufferSize(MUESTRAS, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        AudioTrack pista = new AudioTrack(
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                new AudioFormat.Builder()
                        .setSampleRate(MUESTRAS)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                minimo * 2, AudioTrack.MODE_STREAM, 0);
        pista.setVolume(volumen);
        short[] bloque = new short[minimo / 2];
        Random azar = new Random();
        double frecuencia = 100 + 900 * altura;
        double fase = 0;
        float filtro = 0.05f + 0.95f * altura;
        float anterior = 0;
        pista.play();
        while (activo) {
            for (int i = 0; i < bloque.length; i++) {
                float muestra;
                if (tipo == TONO) {
                    fase += 2 * Math.PI * frecuencia / MUESTRAS;
                    muestra = (float) Math.sin(fase);
                } else {
                    anterior += filtro * (azar.nextFloat() * 2 - 1 - anterior);
                    muestra = anterior;
                }
                bloque[i] = (short) (muestra * Short.MAX_VALUE * 0.8f);
            }
            pista.write(bloque, 0, bloque.length);
        }
        pista.stop();
        pista.release();
    }

    public void detener() {
        activo = false;
        if (hilo != null) {
            try {
                hilo.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            hilo = null;
        }
    }
}
