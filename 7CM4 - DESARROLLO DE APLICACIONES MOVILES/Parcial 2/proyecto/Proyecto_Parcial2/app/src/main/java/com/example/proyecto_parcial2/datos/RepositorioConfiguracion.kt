package com.example.proyecto_parcial2.datos

import android.content.Context
import androidx.core.content.edit

class RepositorioConfiguracion(context: Context) {

    private val prefs = context.getSharedPreferences("configuracion_v2", Context.MODE_PRIVATE)

    private val version = 5

    fun cargar(): Configuracion {
        val defecto = Configuracion()
        val rangos = TipoSensor.entries.associateWith { tipo ->
            RangoSensor(
                minimo = prefs.getFloat("min_${tipo.name}", tipo.minimoDefecto),
                maximo = prefs.getFloat("max_${tipo.name}", tipo.maximoDefecto)
            )
        }
        val guardada = Configuracion(
            ip = prefs.getString("ip", null) ?: defecto.ip,
            puerto = prefs.getInt("puerto", defecto.puerto),
            factorVoltaje = prefs.getFloat("factorVoltaje", defecto.factorVoltaje),
            numAspas = prefs.getInt("numAspas", defecto.numAspas),
            rangos = rangos,
            margenAlerta = prefs.getFloat("margen", defecto.margenAlerta),
            prompt = prefs.getString("prompt", null) ?: defecto.prompt,
            rutaModelo = prefs.getString("rutaModelo", null),
            usarGpu = prefs.getBoolean("usarGpu", defecto.usarGpu)
        )
        val versionGuardada = prefs.getInt("version", 0)
        if (versionGuardada >= version) return guardada
        var actualizada = if (versionGuardada < 4) {
            guardada.copy(rangos = defecto.rangos)
        } else {
            guardada.copy(rangos = guardada.rangos + (TipoSensor.RPM to defecto.rango(TipoSensor.RPM)))
        }
        if (versionGuardada < 3) {
            actualizada = actualizada.copy(margenAlerta = defecto.margenAlerta, prompt = defecto.prompt)
        }
        guardar(actualizada)
        return actualizada
    }

    fun guardar(config: Configuracion) {
        prefs.edit {
            putString("ip", config.ip)
            putInt("puerto", config.puerto)
            putFloat("factorVoltaje", config.factorVoltaje)
            putInt("numAspas", config.numAspas)
            TipoSensor.entries.forEach { tipo ->
                val rango = config.rango(tipo)
                putFloat("min_${tipo.name}", rango.minimo)
                putFloat("max_${tipo.name}", rango.maximo)
            }
            putFloat("margen", config.margenAlerta)
            putString("prompt", config.prompt)
            putString("rutaModelo", config.rutaModelo)
            putBoolean("usarGpu", config.usarGpu)
            putInt("version", version)
        }
    }
}
