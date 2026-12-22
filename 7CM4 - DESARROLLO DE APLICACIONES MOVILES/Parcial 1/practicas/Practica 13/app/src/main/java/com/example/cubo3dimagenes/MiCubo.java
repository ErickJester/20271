package com.example.cubo3dimagenes;

import javax.microedition.khronos.opengles.GL10;
import android.content.Context;
import android.graphics.*;
import android.opengl.*;
import java.nio.*;

public class MiCubo {
    // Nombres de las imágenes, en el mismo orden que imgs (y que las caras)
    public static final String[] NOMBRES = {"escom", "ipn", "f18", "f15", "mexico", "marte"};

    private FloatBuffer vb;
    private FloatBuffer tb;
    private int n = 6;
    private int[] imgs = { R.drawable.escom, R.drawable.ipn, R.drawable.f18,
            R.drawable.f15, R.drawable.mexico, R.drawable.marte };
    private int[] id = new int[n];
    private Context cx;
    // Ejercicio 1: la distancia al centro es igual a la mitad de la cara (1.0)
    // para que las aristas de las caras se unan sin dejar huecos.
    private float tam = 1.0f;

    public MiCubo(Context cx) {
        this.cx = cx;
        ByteBuffer vbb = ByteBuffer.allocateDirect(12 * 4 * n);
        vbb.order(ByteOrder.nativeOrder());
        vb = vbb.asFloatBuffer();
        for (int f = 0; f < n; f++) {
            // Ejercicio 1: cada cara es un cuadrado de 2 x 2, sin ajustar a la proporción
            // de la imagen, para que todas las caras encajen en el cubo.
            float izq = -1.0f;
            float der = 1.0f;
            float tope = 1.0f;
            float base = -1.0f;
            float[] vertices = {
                    izq, base, 0.0f, // 0 = izq-base-frente
                    der, base, 0.0f, // 1 = der-base-frente
                    izq, tope, 0.0f, // 2 = izq-tope-frente
                    der, tope, 0.0f, // 3 = der-tope-frente
            };
            vb.put(vertices);
        }
        vb.position(0);
        float[] coordenadas = {
                0.0f, 1.0f, // A = izq-base
                1.0f, 1.0f, // B = der-base
                0.0f, 0.0f, // C = izq-tope
                1.0f, 0.0f  // D = der-tope
        };
        ByteBuffer bb = ByteBuffer.allocateDirect(coordenadas.length * 4 * n);
        bb.order(ByteOrder.nativeOrder());
        tb = bb.asFloatBuffer();
        for (int c = 0; c < n; c++) {
            tb.put(coordenadas);
        }
        tb.position(0);
    }

    public void draw(GL10 gl) {
        gl.glFrontFace(GL10.GL_CCW);
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY);
        gl.glEnableClientState(GL10.GL_TEXTURE_COORD_ARRAY);
        gl.glVertexPointer(3, GL10.GL_FLOAT, 0, vb);
        gl.glTexCoordPointer(2, GL10.GL_FLOAT, 0, tb);
        // frente
        gl.glPushMatrix();
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[0]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 0, 4);
        gl.glPopMatrix();
        // izquierda
        gl.glPushMatrix();
        gl.glRotatef(270.0f, 0f, 1f, 0f);
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[1]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 4, 4);
        gl.glPopMatrix();
        // atrás
        gl.glPushMatrix();
        gl.glRotatef(180.0f, 0f, 1f, 0f);
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[2]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 8, 4);
        gl.glPopMatrix();
        // derecha
        gl.glPushMatrix();
        gl.glRotatef(90.0f, 0f, 1f, 0f);
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[3]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 12, 4);
        gl.glPopMatrix();
        // tope
        gl.glPushMatrix();
        gl.glRotatef(270.0f, 1f, 0f, 0f);
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[4]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 16, 4);
        gl.glPopMatrix();
        // base
        gl.glPushMatrix();
        gl.glRotatef(90.0f, 1f, 0f, 0f);
        gl.glTranslatef(0f, 0f, tam);
        gl.glBindTexture(GL10.GL_TEXTURE_2D, id[5]);
        gl.glDrawArrays(GL10.GL_TRIANGLE_STRIP, 20, 4);
        gl.glPopMatrix();
        gl.glDisableClientState(GL10.GL_VERTEX_ARRAY);
        gl.glDisableClientState(GL10.GL_TEXTURE_COORD_ARRAY);
    }

    public void loadTexture(GL10 gl) {
        gl.glGenTextures(6, id, 0);
        for (int face = 0; face < n; face++) {
            gl.glBindTexture(GL10.GL_TEXTURE_2D, id[face]);
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MIN_FILTER, GL10.GL_NEAREST);
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MAG_FILTER, GL10.GL_LINEAR);
            // Se decodifica la imagen en cada carga: si la pantalla se recrea (por ejemplo al
            // volver de la lista), el contexto OpenGL se crea otra vez y necesita las imágenes.
            Bitmap bm = BitmapFactory.decodeStream(cx.getResources().openRawResource(imgs[face]));
            GLUtils.texImage2D(GL10.GL_TEXTURE_2D, 0, bm, 0);
            bm.recycle();
        }
    }
}
