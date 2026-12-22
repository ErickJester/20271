package com.example.cubo3d

import android.app.Activity
import android.os.Bundle

// Muestra la figura 3D (cubo, pirámide, cono o esfera) en Kotlin.
class FiguraActivityKt : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val figura = intent.getIntExtra("figura", 0)
        val titulo = intent.getStringExtra("titulo") ?: ""
        setContentView(PerspectivaKt(this, figura, titulo))
    }
}
