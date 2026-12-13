package com.example.sensorfit

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import java.util.Locale

internal fun Context.disponibilidad(@StringRes nombre: Int, disponible: Boolean) =
    getString(
        R.string.disponibilidad,
        getString(nombre),
        getString(if (disponible) R.string.disponible else R.string.ausente),
    )

internal fun ScrollView.desplegable(boton: TextView, panel: View, alAbrir: () -> Unit = {}) {
    boton.setOnClickListener {
        panel.isVisible = !panel.isVisible
        boton.setText(if (panel.isVisible) R.string.ocultar else R.string.datos)
        if (panel.isVisible) {
            alAbrir()
            panel.doOnNextLayout { post { smoothScrollTo(0, getChildAt(0).height) } }
        }
    }
}

internal fun Float?.lectura() =
    if (this == null || !isFinite()) "—"
    else String.format(Locale.forLanguageTag("es-EC"), "%.2f", this)

@Suppress("DEPRECATION")
internal fun Context.pulso(ms: Long) {
    val vibrador =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        else getSystemService(Vibrator::class.java)
    if (vibrador?.hasVibrator() == true)
        vibrador.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
}

/** Evita solicitar una nueva medición de la vista si el texto sigue igual. */
internal fun TextView.actualizarTexto(valor: String) {
    if (text != valor) text = valor
}

internal fun TextView.actualizarTexto(@StringRes recurso: Int) {
    actualizarTexto(context.getString(recurso))
}
