package com.example.myproyecto;

public class Programa {

    public static final Programa[] TODOS = {
            new Programa("RELAJACION", "Aterrizaje · Relajación (α 12 a θ 5 Hz)", false, 12, 5),
            new Programa("CONCENTRACION", "Despegue · Concentración (α 10 a β 18 Hz)", true, 10, 18)
    };

    public static final int MINUTOS_INICIALES = 15;

    public final String clave;
    public final String nombre;
    public final boolean alterna;
    private final float hzInicial;
    private final float hzFinal;

    private Programa(String clave, String nombre, boolean alterna, float hzInicial, float hzFinal) {
        this.clave = clave;
        this.nombre = nombre;
        this.alterna = alterna;
        this.hzInicial = hzInicial;
        this.hzFinal = hzFinal;
    }

    public float hzEn(float avance) {
        return hzInicial + avance * (hzFinal - hzInicial);
    }

    public static Programa buscar(String clave) {
        for (Programa programa : TODOS) {
            if (programa.clave.equals(clave)) return programa;
        }
        return TODOS[0];
    }

    @Override
    public String toString() {
        return nombre;
    }
}
