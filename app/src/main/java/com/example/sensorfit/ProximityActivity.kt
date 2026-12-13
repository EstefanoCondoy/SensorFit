package com.example.sensorfit

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.example.sensorfit.databinding.ActivityProximityBinding
import java.text.NumberFormat
import java.util.Locale

class ProximityActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var vista: ActivityProximityBinding
    private val gestor by lazy { getSystemService(SensorManager::class.java) }
    private val proximidad by lazy { gestor?.getDefaultSensor(Sensor.TYPE_PROXIMITY) }
    private val formatoDistancia = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC")).apply {
        maximumFractionDigits = 2
    }
    private var deteccionSolicitada = false
    private var escuchando = false
    private var cercaAnterior: Boolean? = null
    private var acercamientos = 0
    private var pulso: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vista = ActivityProximityBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)

        acercamientos = savedInstanceState?.getInt(CLAVE_TOTAL) ?: 0
        deteccionSolicitada = savedInstanceState?.getBoolean(CLAVE_ACTIVO) ?: false
        vista.volver.setOnClickListener { finish() }
        vista.activar.setOnClickListener {
            deteccionSolicitada = true
            iniciarEscucha()
        }
        vista.desactivar.setOnClickListener {
            deteccionSolicitada = false
            detenerEscucha()
            mostrarEstadoSinLectura(R.string.proximidad_inactivo)
        }
        vista.reiniciar.setOnClickListener {
            acercamientos = 0
            mostrarTotal()
        }
        mostrarTotal()
    }

    override fun onResume() {
        super.onResume()
        when {
            proximidad == null -> mostrarEstadoSinLectura(R.string.proximidad_ausente)
            deteccionSolicitada -> iniciarEscucha()
            else -> mostrarEstadoSinLectura(R.string.proximidad_inactivo)
        }
    }

    override fun onPause() {
        detenerEscucha()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(CLAVE_ACTIVO, deteccionSolicitada)
        outState.putInt(CLAVE_TOTAL, acercamientos)
        super.onSaveInstanceState(outState)
    }

    private fun iniciarEscucha() {
        val sensor = proximidad ?: return
        if (escuchando) return

        cercaAnterior = null
        escuchando = gestor?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
        if (!escuchando) {
            deteccionSolicitada = false
            mostrarEstadoSinLectura(R.string.proximidad_error)
            return
        }
        mostrarEstadoSinLectura(R.string.proximidad_esperando)
    }

    private fun detenerEscucha() {
        if (escuchando) gestor?.unregisterListener(this)
        escuchando = false
        cercaAnterior = null
        detenerPulso()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!escuchando || event.sensor.type != Sensor.TYPE_PROXIMITY) return

        val distancia = event.values[0]
        // En sensores binarios, el valor lejano equivale al alcance máximo.
        val cerca = distancia < event.sensor.maximumRange
        vista.lecturaProximidad.text = getString(R.string.valor_cm, formatoDistancia.format(distancia))
        if (cerca == cercaAnterior) return

        // La primera lectura establece el estado. Solo contamos la transición lejano → cercano.
        if (cerca && cercaAnterior == false) {
            acercamientos++
            mostrarTotal()
            vibrar()
        }
        cercaAnterior = cerca
        pintarEstado(
            if (cerca) R.string.objeto_cercano else R.string.objeto_lejano,
            if (cerca) R.color.alerta else R.color.verde
        )
        iniciarPulso(cerca)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun mostrarEstadoSinLectura(@StringRes estado: Int) {
        pintarEstado(estado, R.color.celeste)
        vista.lecturaProximidad.setText(R.string.sin_lectura)
        vista.activar.isEnabled = proximidad != null && !escuchando
        vista.desactivar.isEnabled = escuchando
    }

    private fun pintarEstado(@StringRes estado: Int, @ColorRes color: Int) {
        val tinte = ColorStateList.valueOf(getColor(color))
        vista.estadoProximidad.setText(estado)
        vista.estadoProximidad.setTextColor(tinte)
        vista.iconoProximidad.imageTintList = tinte
        vista.ondasFijas.imageTintList = tinte
        vista.ondaAnimada.imageTintList = tinte
    }

    private fun mostrarTotal() {
        vista.totalAcercamientos.text = getString(R.string.total_acercamientos, acercamientos)
        vista.reiniciar.isEnabled = acercamientos > 0
    }

    private fun iniciarPulso(cerca: Boolean) {
        detenerPulso()
        if (!ValueAnimator.areAnimatorsEnabled()) return

        pulso = ObjectAnimator.ofPropertyValuesHolder(
            vista.ondaAnimada,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.68f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.68f, 1f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0f)
        ).apply {
            duration = if (cerca) 850 else 1700
            interpolator = DecelerateInterpolator()
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun detenerPulso() {
        pulso?.cancel()
        pulso = null
        vista.ondaAnimada.alpha = 0f
    }

    @Suppress("DEPRECATION")
    private fun vibrar() {
        val vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            getSystemService(Vibrator::class.java)
        }
        if (vibrador?.hasVibrator() == true) {
            vibrador.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private companion object {
        const val CLAVE_TOTAL = "acercamientos"
        const val CLAVE_ACTIVO = "deteccion_activa"
    }
}
