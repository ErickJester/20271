package com.example.cubo3d

import kotlin.math.*

// Versión en Kotlin de Obj. figura: 0 = cubo, 1 = pirámide, 2 = cono, 3 = esfera.
class Punto2D(val x: Float, val y: Float)

class Punto3D(x: Double, y: Double, z: Double) {
    val x = x.toFloat()
    val y = y.toFloat()
    val z = z.toFloat()
}

class ObjKt(figura: Int) {
    var rho = 0f
    var theta = 0.3f
    var phi = 1.3f
    var d = 0f
    var objSize = 0f
    private var v11 = 0f; private var v12 = 0f; private var v13 = 0f
    private var v21 = 0f; private var v22 = 0f; private var v23 = 0f
    private var v32 = 0f; private var v33 = 0f; private var v43 = 0f

    val w: Array<Punto3D>
    val aristas: List<IntArray>
    val vScr: Array<Punto2D?>

    init {
        val v = ArrayList<Punto3D>()
        val e = ArrayList<IntArray>()
        when (figura) {
            1 -> { // Pirámide: base cuadrada y vértice arriba
                v.add(Punto3D(1.0, -1.0, -1.0))
                v.add(Punto3D(1.0, 1.0, -1.0))
                v.add(Punto3D(-1.0, 1.0, -1.0))
                v.add(Punto3D(-1.0, -1.0, -1.0))
                v.add(Punto3D(0.0, 0.0, 1.0))
                for (i in 0 until 4) {
                    e.add(intArrayOf(i, (i + 1) % 4)) // aristas de la base
                    e.add(intArrayOf(i, 4))           // aristas laterales
                }
            }
            2 -> { // Cono: base circular y vértice arriba
                val n = 24
                for (i in 0 until n) {
                    val a = 2 * PI * i / n
                    v.add(Punto3D(cos(a), sin(a), -1.0))
                }
                v.add(Punto3D(0.0, 0.0, 1.0))
                for (i in 0 until n) {
                    e.add(intArrayOf(i, (i + 1) % n)) // círculo de la base
                    e.add(intArrayOf(i, n))           // líneas hacia el vértice
                }
            }
            3 -> { // Esfera: paralelos y meridianos
                val anillos = 5
                val n = 24
                for (k in 1..anillos) {
                    val lat = Math.toRadians(-90.0 + 180.0 * k / (anillos + 1))
                    for (j in 0 until n) {
                        val lon = 2 * PI * j / n
                        v.add(Punto3D(cos(lat) * cos(lon), cos(lat) * sin(lon), sin(lat)))
                    }
                }
                val sur = v.size
                v.add(Punto3D(0.0, 0.0, -1.0))
                val norte = v.size
                v.add(Punto3D(0.0, 0.0, 1.0))
                for (k in 0 until anillos) {
                    for (j in 0 until n) {
                        e.add(intArrayOf(k * n + j, k * n + (j + 1) % n)) // paralelo
                        if (j % 2 == 0 && k < anillos - 1) {
                            e.add(intArrayOf(k * n + j, (k + 1) * n + j)) // meridiano
                        }
                    }
                }
                for (j in 0 until n step 2) {
                    e.add(intArrayOf(sur, j))
                    e.add(intArrayOf(norte, (anillos - 1) * n + j))
                }
            }
            else -> { // Cubo
                v.add(Punto3D(1.0, -1.0, -1.0)) // desde la base
                v.add(Punto3D(1.0, 1.0, -1.0))
                v.add(Punto3D(-1.0, 1.0, -1.0))
                v.add(Punto3D(-1.0, -1.0, -1.0))
                v.add(Punto3D(1.0, -1.0, 1.0))
                v.add(Punto3D(1.0, 1.0, 1.0))
                v.add(Punto3D(-1.0, 1.0, 1.0))
                v.add(Punto3D(-1.0, -1.0, 1.0))
                for (i in 0 until 4) {
                    e.add(intArrayOf(i, (i + 1) % 4))         // aristas horizontales inferiores
                    e.add(intArrayOf(4 + i, 4 + (i + 1) % 4)) // aristas horizontales superiores
                    e.add(intArrayOf(i, 4 + i))               // aristas verticales
                }
            }
        }
        w = v.toTypedArray()
        aristas = e
        vScr = arrayOfNulls(w.size)
        // objSize = distancia máxima entre vértices opuestos (para el cubo, sqrt(12))
        var max = 0f
        for (p in w) {
            max = max(max, sqrt(p.x * p.x + p.y * p.y + p.z * p.z))
        }
        objSize = 2 * max
        rho = 5 * objSize // para cambiar la perspectiva
    }

    private fun initPersp() {
        val costh = cos(theta)
        val sinth = sin(theta)
        val cosph = cos(phi)
        val sinph = sin(phi)
        v11 = -sinth; v12 = -cosph * costh; v13 = sinph * costh
        v21 = costh; v22 = -cosph * sinth; v23 = sinph * sinth
        v32 = sinph; v33 = cosph; v43 = -rho
    }

    fun eyeAndScreen() {
        initPersp()
        for (i in w.indices) {
            val p = w[i]
            val x = v11 * p.x + v21 * p.y
            val y = v12 * p.x + v22 * p.y + v32 * p.z
            val z = v13 * p.x + v23 * p.y + v33 * p.z + v43
            vScr[i] = Punto2D(-d * x / z, -d * y / z)
        }
    }
}
