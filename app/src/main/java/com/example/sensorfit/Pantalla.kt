package com.example.sensorfit

import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

internal fun AppCompatActivity.mostrarPantalla(vista: View) {
    val fondo = getColor(R.color.fondo)
    enableEdgeToEdge(SystemBarStyle.dark(fondo), SystemBarStyle.dark(fondo))
    setContentView(vista)
    ViewCompat.setOnApplyWindowInsetsListener(vista) { raiz, insets ->
        val margenes = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        raiz.setPadding(margenes.left, margenes.top, margenes.right, margenes.bottom)
        insets
    }
}
