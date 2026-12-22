package com.example.myproyecto;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class AdminSQLiteOpenHelper extends SQLiteOpenHelper {

    public AdminSQLiteOpenHelper(Context context) {
        super(context, "BD_Relax", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table usuarios(" +
                "alias text primary key," +
                "password text," +
                "volMax integer," +
                "brilloMax integer," +
                "tonoRuido text," +
                "ultimoPrograma text)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("drop table if exists usuarios");
        onCreate(db);
    }

    public boolean registrar(String alias, String password) {
        ContentValues registro = new ContentValues();
        registro.put("alias", alias);
        registro.put("password", password);
        registro.put("volMax", 50);
        registro.put("brilloMax", 60);
        registro.put("tonoRuido", "50");
        return getWritableDatabase().insert("usuarios", null, registro) != -1;
    }

    public boolean validar(String alias, String password) {
        try (Cursor fila = getReadableDatabase().rawQuery(
                "select password from usuarios where alias = ?", new String[]{alias})) {
            return fila.moveToFirst() && password.equals(fila.getString(0));
        }
    }

    public Ajustes leer(String alias) {
        Ajustes ajustes = new Ajustes();
        try (Cursor fila = getReadableDatabase().rawQuery(
                "select volMax, brilloMax, tonoRuido, ultimoPrograma from usuarios where alias = ?",
                new String[]{alias})) {
            if (fila.moveToFirst()) {
                ajustes.volumen = fila.getInt(0);
                ajustes.brillo = fila.getInt(1);
                if (fila.getString(2) != null) ajustes.tono = Integer.parseInt(fila.getString(2));
                ajustes.programa = fila.getString(3);
            }
        }
        return ajustes;
    }

    public void guardar(String alias, Ajustes ajustes) {
        ContentValues registro = new ContentValues();
        registro.put("volMax", ajustes.volumen);
        registro.put("brilloMax", ajustes.brillo);
        registro.put("tonoRuido", String.valueOf(ajustes.tono));
        registro.put("ultimoPrograma", ajustes.programa);
        getWritableDatabase().update("usuarios", registro, "alias = ?", new String[]{alias});
    }

    public static class Ajustes {
        int volumen = 50;
        int brillo = 60;
        int tono = 50;
        String programa;
    }
}
