package com.example.sensorfit

import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.view.updateLayoutParams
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
        // Los límites del ScrollView deben coincidir con la zona visible, incluso
        // al enfocar controles situados debajo de la barra de navegación.
        val actual = raiz.layoutParams as MarginLayoutParams
        if (actual.leftMargin != margenes.left || actual.rightMargin != margenes.right ||
            actual.topMargin != margenes.top || actual.bottomMargin != margenes.bottom) {
            raiz.updateLayoutParams<MarginLayoutParams> {
                setMargins(margenes.left, margenes.top, margenes.right, margenes.bottom)
            }
        }
        insets
    }
}
