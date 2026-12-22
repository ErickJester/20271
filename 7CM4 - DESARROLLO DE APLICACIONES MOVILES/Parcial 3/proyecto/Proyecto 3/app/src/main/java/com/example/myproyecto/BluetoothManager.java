package com.example.myproyecto;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressLint("MissingPermission")
public class BluetoothManager {

    public interface ConnectionCallback {
        void onConnected();

        void onError(String message);
    }

    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static BluetoothManager instance;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile BluetoothSocket socket;

    public static synchronized BluetoothManager getInstance() {
        if (instance == null) instance = new BluetoothManager();
        return instance;
    }

    public List<BluetoothDevice> vinculados() {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || !adapter.isEnabled()) return new ArrayList<>();
        return new ArrayList<>(adapter.getBondedDevices());
    }

    public boolean conectado() {
        BluetoothSocket actual = socket;
        return actual != null && actual.isConnected();
    }

    public void conectar(BluetoothDevice device, ConnectionCallback callback) {
        executor.execute(() -> {
            cerrar();
            try {
                BluetoothSocket nuevo = device.createRfcommSocketToServiceRecord(SPP_UUID);
                socket = nuevo;
                nuevo.connect();
                callback.onConnected();
            } catch (IOException | SecurityException e) {
                cerrar();
                callback.onError(e.getMessage());
            }
        });
    }

    public void enviar(String dato) {
        executor.execute(() -> {
            BluetoothSocket actual = socket;
            if (actual == null) return;
            try {
                actual.getOutputStream().write(dato.getBytes());
            } catch (IOException e) {
                cerrar();
            }
        });
    }

    private void cerrar() {
        BluetoothSocket actual = socket;
        socket = null;
        if (actual == null) return;
        try {
            actual.close();
        } catch (IOException ignorada) {
            socket = null;
        }
    }
}
