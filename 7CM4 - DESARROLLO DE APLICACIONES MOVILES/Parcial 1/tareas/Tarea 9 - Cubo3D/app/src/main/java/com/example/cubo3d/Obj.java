package com.example.cubo3d;

import java.util.ArrayList;

// Datos del objeto 3D (adaptación de la clase Obj del programa de escritorio CuboGira).
// figura: 0 = cubo, 1 = pirámide, 2 = cono, 3 = esfera.
class Obj {
    float rho, theta = 0.3F, phi = 1.3F, d, objSize, v11, v12, v13, v21, v22, v23, v32, v33, v43; // elementos de la matriz V
    Point3D[] w;     // coordenadas universales
    Point2D[] vScr;  // coordenadas de la pantalla
    int[][] aristas; // pares de vértices que se unen con una línea

    Obj(int figura) {
        ArrayList<Point3D> v = new ArrayList<Point3D>();
        ArrayList<int[]> e = new ArrayList<int[]>();
        switch (figura) {
            case 1: // Pirámide: base cuadrada y vértice arriba
                v.add(new Point3D(1, -1, -1));
                v.add(new Point3D(1, 1, -1));
                v.add(new Point3D(-1, 1, -1));
                v.add(new Point3D(-1, -1, -1));
                v.add(new Point3D(0, 0, 1));
                for (int i = 0; i < 4; i++) {
                    e.add(new int[]{i, (i + 1) % 4}); // aristas de la base
                    e.add(new int[]{i, 4});           // aristas laterales
                }
                break;
            case 2: { // Cono: base circular y vértice arriba
                int n = 24;
                for (int i = 0; i < n; i++) {
                    double a = 2 * Math.PI * i / n;
                    v.add(new Point3D(Math.cos(a), Math.sin(a), -1));
                }
                v.add(new Point3D(0, 0, 1));
                for (int i = 0; i < n; i++) {
                    e.add(new int[]{i, (i + 1) % n}); // círculo de la base
                    e.add(new int[]{i, n});           // líneas hacia el vértice
                }
                break;
            }
            case 3: { // Esfera: paralelos y meridianos
                int anillos = 5, n = 24;
                for (int k = 1; k <= anillos; k++) {
                    double lat = Math.toRadians(-90 + 180.0 * k / (anillos + 1));
                    for (int j = 0; j < n; j++) {
                        double lon = 2 * Math.PI * j / n;
                        v.add(new Point3D(Math.cos(lat) * Math.cos(lon), Math.cos(lat) * Math.sin(lon), Math.sin(lat)));
                    }
                }
                int sur = v.size();
                v.add(new Point3D(0, 0, -1));
                int norte = v.size();
                v.add(new Point3D(0, 0, 1));
                for (int k = 0; k < anillos; k++) {
                    for (int j = 0; j < n; j++) {
                        e.add(new int[]{k * n + j, k * n + (j + 1) % n}); // paralelo
                        if (j % 2 == 0 && k < anillos - 1) {
                            e.add(new int[]{k * n + j, (k + 1) * n + j}); // meridiano
                        }
                    }
                }
                for (int j = 0; j < n; j += 2) {
                    e.add(new int[]{sur, j});
                    e.add(new int[]{norte, (anillos - 1) * n + j});
                }
                break;
            }
            default: // Cubo
                v.add(new Point3D(1, -1, -1)); // desde la base
                v.add(new Point3D(1, 1, -1));
                v.add(new Point3D(-1, 1, -1));
                v.add(new Point3D(-1, -1, -1));
                v.add(new Point3D(1, -1, 1));
                v.add(new Point3D(1, 1, 1));
                v.add(new Point3D(-1, 1, 1));
                v.add(new Point3D(-1, -1, 1));
                for (int i = 0; i < 4; i++) {
                    e.add(new int[]{i, (i + 1) % 4});         // aristas horizontales inferiores
                    e.add(new int[]{4 + i, 4 + (i + 1) % 4}); // aristas horizontales superiores
                    e.add(new int[]{i, 4 + i});               // aristas verticales
                }
        }
        w = v.toArray(new Point3D[0]);
        aristas = e.toArray(new int[0][]);
        vScr = new Point2D[w.length];
        // objSize = distancia máxima entre vértices opuestos (para el cubo, sqrt(12))
        float max = 0;
        for (Point3D p : w) {
            max = Math.max(max, (float) Math.sqrt(p.x * p.x + p.y * p.y + p.z * p.z));
        }
        objSize = 2 * max;
        rho = 5 * objSize; // para cambiar la perspectiva
    }

    void initPersp() {
        float costh = (float) Math.cos(theta), sinth = (float) Math.sin(theta),
                cosph = (float) Math.cos(phi), sinph = (float) Math.sin(phi);
        v11 = -sinth; v12 = -cosph * costh; v13 = sinph * costh;
        v21 = costh; v22 = -cosph * sinth; v23 = sinph * sinth;
        v32 = sinph; v33 = cosph; v43 = -rho;
    }

    void eyeAndScreen() {
        initPersp();
        for (int i = 0; i < w.length; i++) {
            Point3D p = w[i];
            float x = v11 * p.x + v21 * p.y, y = v12 * p.x + v22 * p.y + v32 * p.z,
                    z = v13 * p.x + v23 * p.y + v33 * p.z + v43;
            vScr[i] = new Point2D(-d * x / z, -d * y / z);
        }
    }
}

class Point2D {
    float x, y;

    Point2D(float x, float y) {
        this.x = x;
        this.y = y;
    }
}

class Point3D {
    float x, y, z;

    Point3D(double x, double y, double z) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
    }
}
