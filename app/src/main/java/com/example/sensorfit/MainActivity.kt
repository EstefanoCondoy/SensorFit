package com.example.sensorfit

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.sensorfit.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vista = ActivityMainBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)
        val gestor = getSystemService(SensorManager::class.java)
        fun estado(nombre: Int, tipo: Int) =
            disponibilidad(nombre, gestor?.getDefaultSensor(tipo) != null)
        with(vista) {
            pasos.portada = true
            mascota.portada = true
            juego.portada = true
            sensor0.text = estado(R.string.acelerometro, Sensor.TYPE_ACCELEROMETER)
            sensor1.text =
                listOf(
                        estado(R.string.proximidad, Sensor.TYPE_PROXIMITY),
                        estado(R.string.luz, Sensor.TYPE_LIGHT),
                    )
                    .joinToString("\n")
            sensor2.text = if (
                gestor?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) == null &&
                gestor?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
            ) {
                getString(R.string.control_inclinacion)
            } else {
                estado(R.string.giroscopio, Sensor.TYPE_GYROSCOPE)
            }
            tarjeta0.setOnClickListener {
                startActivity(Intent(this@MainActivity, StepCounterActivity::class.java))
            }
            tarjeta1.setOnClickListener {
                startActivity(Intent(this@MainActivity, ProximityActivity::class.java))
            }
            tarjeta2.setOnClickListener {
                startActivity(Intent(this@MainActivity, GyroscopeActivity::class.java))
            }
        }
    }
}
