package com.example.guiaparcial1

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val vista = findViewById<PatronView>(R.id.patron)
        vista.alTerminar = { valido ->
            if (valido) {
                Toast.makeText(this, R.string.patron_valido, Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, ValoresActivity::class.java))
            } else {
                Toast.makeText(this, R.string.patron_invalido, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
