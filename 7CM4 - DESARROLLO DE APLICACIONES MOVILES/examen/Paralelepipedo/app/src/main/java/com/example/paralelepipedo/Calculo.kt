package com.example.paralelepipedo

import kotlin.math.abs
import kotlin.math.sqrt

fun determinante(m: List<Double>): Double =
    m[0] * (m[4] * m[8] - m[5] * m[7]) -
            m[1] * (m[3] * m[8] - m[5] * m[6]) +
            m[2] * (m[3] * m[7] - m[4] * m[6])

fun volumen(m: List<Double>): Double = abs(determinante(m))

fun areaCara(a: List<Double>, b: List<Double>): Double {
    val x = a[1] * b[2] - a[2] * b[1]
    val y = a[2] * b[0] - a[0] * b[2]
    val z = a[0] * b[1] - a[1] * b[0]
    return sqrt(x * x + y * y + z * z)
}

fun area(m: List<Double>): Double {
    val (v1, v2, v3) = m.chunked(3)
    return 2 * (areaCara(v1, v2) + areaCara(v2, v3) + areaCara(v1, v3))
}
