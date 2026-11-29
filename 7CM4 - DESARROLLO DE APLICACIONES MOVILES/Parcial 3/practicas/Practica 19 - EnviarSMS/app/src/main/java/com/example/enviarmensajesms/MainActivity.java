package com.example.enviarmensajesms;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.*;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_SEND_SMS = 1000;
    private static final String ACTION_SMS_SENT = "com.example.enviarmensajesms.SMS_SENT";

    Button Enviar;
    EditText etNumero;
    EditText etMensaje;
    TextView tvEstado;

    private final BroadcastReceiver smsSentReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String resultado;
            switch (getResultCode()) {
                case Activity.RESULT_OK:
                    resultado = "SMS confirmado por el modem (RESULT_OK).";
                    break;
                case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                    resultado = "Fallo genérico al enviar (RESULT_ERROR_GENERIC_FAILURE).";
                    break;
                case SmsManager.RESULT_ERROR_NO_SERVICE:
                    resultado = "Sin servicio de red (RESULT_ERROR_NO_SERVICE).";
                    break;
                case SmsManager.RESULT_ERROR_RADIO_OFF:
                    resultado = "Radio apagada (RESULT_ERROR_RADIO_OFF).";
                    break;
                default:
                    resultado = "Código de resultado: " + getResultCode();
            }
            Toast.makeText(context, resultado, Toast.LENGTH_LONG).show();
            if (tvEstado != null) {
                tvEstado.setText("Estado: " + resultado);
            }
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        etNumero = findViewById(R.id.etNumero);
        etMensaje = findViewById(R.id.etMensaje);
        Enviar = (Button) findViewById(R.id.btnEnviar);
        tvEstado = findViewById(R.id.tvEstado);

        IntentFilter filtro = new IntentFilter(ACTION_SMS_SENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Exported: el broadcast de confirmación lo envía el proceso de telefonía (otro UID),
            // no esta misma app, así que RECEIVER_NOT_EXPORTED bloquearía la entrega.
            registerReceiver(smsSentReceiver, filtro, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(smsSentReceiver, filtro);
        }

        if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(MainActivity.this,
                    new String[]{Manifest.permission.SEND_SMS}, REQ_SEND_SMS);
        }

        Enviar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String numero = etNumero.getText().toString().trim();
                String mensaje = etMensaje.getText().toString().trim();
                if (numero.isEmpty() || mensaje.isEmpty()) {
                    Toast.makeText(getApplicationContext(), "Captura número y mensaje.", Toast.LENGTH_LONG).show();
                    return;
                }
                enviarMensaje(numero, mensaje);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_SEND_SMS) {
            boolean concedido = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, concedido ? "Permiso SEND_SMS concedido." : "Permiso SEND_SMS denegado.", Toast.LENGTH_SHORT).show();
        }
    }

    private void enviarMensaje(String numero, String mensaje) {
        try {
            SmsManager sms = SmsManager.getDefault();
            PendingIntent sentPI = PendingIntent.getBroadcast(this, 0,
                    new Intent(ACTION_SMS_SENT),
                    PendingIntent.FLAG_IMMUTABLE);
            sms.sendTextMessage(numero, null, mensaje, sentPI, null);
            Toast.makeText(getApplicationContext(), "Mensaje entregado al modem, esperando confirmación…", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), "Mensaje no enviado, datos incorrectos.", Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(smsSentReceiver);
    }
}
