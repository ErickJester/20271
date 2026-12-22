package com.example.llamadaagenda;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AgendaBD extends SQLiteOpenHelper {

    public static class Contacto {
        public final String nombre;
        public final String telefono;

        Contacto(String nombre, String telefono) {
            this.nombre = nombre;
            this.telefono = telefono;
        }

        @Override
        public String toString() {
            return nombre + "  " + telefono;
        }
    }

    public AgendaBD(Context context) {
        super(context, "agenda.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE contactos (nombre TEXT PRIMARY KEY, telefono TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int anterior, int nueva) {
        db.execSQL("DROP TABLE IF EXISTS contactos");
        onCreate(db);
    }

    public void guardar(String nombre, String telefono) {
        ContentValues valores = new ContentValues();
        valores.put("nombre", nombre);
        valores.put("telefono", telefono);
        getWritableDatabase().insertWithOnConflict("contactos", null, valores,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void borrar(String nombre) {
        getWritableDatabase().delete("contactos", "nombre = ?", new String[]{nombre});
    }

    public List<Contacto> todos() {
        List<Contacto> lista = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT nombre, telefono FROM contactos ORDER BY nombre", null)) {
            while (c.moveToNext()) {
                lista.add(new Contacto(c.getString(0), c.getString(1)));
            }
        }
        return lista;
    }

    private static String simple(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    public Contacto buscar(String dicho) {
        String frase = simple(dicho);
        for (Contacto contacto : todos()) {
            if (frase.contains(simple(contacto.nombre))) {
                return contacto;
            }
        }
        return null;
    }
}
