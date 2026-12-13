package com.example.sensorfit

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.sensorfit.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vista = ActivityMainBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)

        vista.tarjetaPasos.setOnClickListener {
            startActivity(Intent(this, StepCounterActivity::class.java))
        }
        vista.tarjetaProximidad.setOnClickListener {
            startActivity(Intent(this, ProximityActivity::class.java))
        }
    }
}
