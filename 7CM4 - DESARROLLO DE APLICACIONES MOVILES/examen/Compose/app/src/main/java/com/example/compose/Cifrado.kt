package com.example.compose

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object Cifrado {
    private val llave = SecretKeySpec("1234567890123456".toByteArray(), "AES")

    fun cifrar(texto: String): String {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.ENCRYPT_MODE, llave)
        return Base64.encodeToString(cipher.doFinal(texto.toByteArray()), Base64.NO_WRAP)
    }

    fun descifrar(guardado: String): String {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, llave)
        return String(cipher.doFinal(Base64.decode(guardado, Base64.NO_WRAP)))
    }
}
