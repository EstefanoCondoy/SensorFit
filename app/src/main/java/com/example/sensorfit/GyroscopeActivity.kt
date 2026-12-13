package com.example.sensorfit

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.sensorfit.databinding.ActivityGyroscopeBinding

class Partida : ViewModel() {
    internal var motor: DodgeGameEngine? = null
}

class GyroscopeActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var vista: ActivityGyroscopeBinding
    private lateinit var motor: DodgeGameEngine
    private val gestor by lazy { getSystemService(SensorManager::class.java) }
    private val sensor by lazy { gestor?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }
    private val detector = DetectorGiroscopio()
    private var registrado = false
    private var error = false

    private var ultimaMuestra = 0L
    private var vidasAnteriores = 3

    private var x = Float.NaN
    private var y = Float.NaN
    private var z = Float.NaN
    private val ahora
        get() = SystemClock.elapsedRealtime()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vista = ActivityGyroscopeBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)
        val datos = applicationContext.getSharedPreferences("dodge", MODE_PRIVATE)
        val partida = ViewModelProvider(this)[Partida::class.java]
        motor =
            partida.motor
                ?: DodgeGameEngine(
                        datos.getInt("record", 0),
                        { datos.edit { putInt("record", it) } },
                    )
                    .also { partida.motor = it }
        vidasAnteriores = motor.vidas
        vista.root.desplegable(vista.datos, vista.panel, ::mostrar)
        vista.juego.motor = motor

        vista.volver.setOnClickListener { finish() }
        vista.accion.setOnClickListener {
            when (motor.fase) {
                Fase.INICIO,
                Fase.FIN -> calibrar(nueva = true)
                Fase.PAUSA -> calibrar(nueva = false)
                else -> pausar()
            }
        }
        vista.calibrar.setOnClickListener { calibrar(nueva = false) }
        vista.ajuste.value = datos.getFloat("sensibilidad", 7f)
        sensibilidad(vista.ajuste.value)
        vista.ajuste.addOnChangeListener { _, valor, _ ->
            sensibilidad(valor)
            datos.edit { putFloat("sensibilidad", valor) }
        }
        mostrar()
    }

    private fun sensibilidad(valor: Float) {
        detector.umbral = 15f - valor
        vista.sensibilidad.text =
            getString(R.string.sensibilidad, valor.toInt(), detector.umbral.toInt())
        vista.ajuste.contentDescription = vista.sensibilidad.text
    }

    private fun calibrar(nueva: Boolean) {
        val gyro = sensor ?: return
        detector.reiniciar()
        vista.juego.destino = 0
        if (!registrado) registrado = gestor?.registerListener(this, gyro, 16_667) == true
        error = !registrado
        if (registrado) {
            if (nueva) {
                motor.empezar()
                vidasAnteriores = motor.vidas
            } else motor.recalibrar()
            ultimaMuestra = ahora
            vista.root.removeCallbacks(refresco)
            vista.root.post(refresco)
            vista.juego.animar = true
            vista.juego.keepScreenOn = true
            vista.root.smoothScrollTo(0, 0)
        }
        mostrar()
    }

    private fun liberar() {
        if (registrado) gestor?.unregisterListener(this)
        vista.root.removeCallbacks(refresco)
        registrado = false
        vista.juego.keepScreenOn = false
    }

    private fun pausar() {
        motor.pausa()
        liberar()
        vista.juego.animar = false
        vista.juego.invalidate()
        mostrar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!::motor.isInitialized) return
        if (!hasFocus) pausar()
        else if (motor.fase == Fase.INICIO && sensor != null) vista.juego.animar = true
    }

    override fun onPause() {
        pausar()
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!registrado || event.sensor.type != Sensor.TYPE_GYROSCOPE || event.values.size < 3)
            return
        if (motor.fase == Fase.FIN) return
        val (a, b, c) = event.values
        if (!detector.muestra(a, b, c, event.timestamp)) return
        ultimaMuestra = ahora
        x = a
        y = b
        z = c
        vista.juego.destino = detector.carril
        if (detector.calibrado) motor.listo() else motor.recalibrar()
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private val refresco =
        object : Runnable {
            override fun run() {
                if (!registrado) return
                if (ahora - ultimaMuestra > 1200L) {
                    error = true
                    pausar()
                    return
                }
                if (motor.vidas < vidasAnteriores) pulso(65)
                vidasAnteriores = motor.vidas
                if (motor.fase == Fase.FIN) liberar()
                mostrar()
                if (registrado) vista.root.postDelayed(this, 125)
            }
        }

    private fun mostrar() =
        with(vista) {
            val fase = motor.fase

            vidas.actualizarTexto(getString(R.string.vidas, motor.vidas))
            puntos.actualizarTexto(getString(R.string.puntos, motor.puntos))
            record.actualizarTexto(
                getString(R.string.marcador, motor.record, motor.nivel, motor.esquivas)
            )
            accion.isEnabled = sensor != null
            accion.actualizarTexto(
                when (fase) {
                    Fase.INICIO -> R.string.jugar
                    Fase.FIN -> R.string.otra
                    Fase.PAUSA -> R.string.reanudar
                    else -> R.string.pausar
                }
            )
            calibrar.isVisible = registrado
            instruccion.actualizarTexto(
                when {
                    sensor == null -> R.string.sin_giro
                    error -> R.string.error_giro
                    fase == Fase.CALIBRANDO -> R.string.quieto
                    fase == Fase.JUEGO -> R.string.esquiva
                    else -> R.string.girar
                }
            )
            if (panel.isVisible || !registrado) {
                val carril =
                    when (detector.carril) {
                        -1 -> "Izquierdo"
                        1 -> "Derecho"
                        else -> "Central"
                    }
                val estado =
                    when {
                        !registrado -> "Inactivo"
                        detector.calibrado -> "Calibrado"
                        else -> "Calibrando"
                    }
                lecturas.actualizarTexto(
                    listOfNotNull(
                            disponibilidad(R.string.giroscopio, sensor != null),
                            sensor?.name,
                            "$estado · Carril $carril",
                            "Giro relativo ${detector.grados.lectura()}°",
                            "Velocidad angular en rad/s",
                            getString(R.string.ejes, x.lectura(), y.lectura(), z.lectura()),
                            "Sesgo Z ${detector.sesgo.lectura()} rad/s",
                        )
                        .joinToString("\n")
                )
            }
        }
}
