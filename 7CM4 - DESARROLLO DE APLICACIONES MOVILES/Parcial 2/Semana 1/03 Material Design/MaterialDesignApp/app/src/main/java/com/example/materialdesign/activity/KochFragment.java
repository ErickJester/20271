package com.example.materialdesign.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.materialdesign.R;

// Ejercicio 2: la clase K (probada en escritorio) incorporada a la app móvil.
public class KochFragment extends Fragment {
    private int nivel = 1;
    private K figura;
    private TextView tvNivel;

    public KochFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_koch, container, false);
        tvNivel = v.findViewById(R.id.tvNivel);
        FrameLayout cont = v.findViewById(R.id.contenedor_koch);
        figura = new K(requireContext(), nivel, Color.rgb(197, 17, 98));
        // Cada toque sube una iteración (1 a 6) y vuelve a 1 después del 6.
        figura.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    nivel = nivel % 6 + 1;
                    figura.level = nivel;
                    actualizaTexto();
                    figura.invalidate();
                }
                return true;
            }
        });
        cont.addView(figura);
        actualizaTexto();
        return v;
    }

    private void actualizaTexto() {
        tvNivel.setText("Iteraciones: " + nivel);
    }
}
