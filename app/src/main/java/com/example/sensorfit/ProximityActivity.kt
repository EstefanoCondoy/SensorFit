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
    private val sensorLuz by lazy { gestor?.getDefaultSensor(Sensor.TYPE_LIGHT) }
    private val sensorSeleccionado get() = if (modoPalma) sensorLuz else proximidad
    private val detectorPalma = DetectorPalma()
    private val formatoLectura = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC")).apply {
        maximumFractionDigits = 2
    }
    private var modoPalma = false
    private var deteccionSolicitada = false
    private var escuchando = false
    private var cercaAnterior: Boolean? = null
    private var acercamientos = 0
    private var palmas = 0
    private var pulso: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vista = ActivityProximityBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)

        acercamientos = savedInstanceState?.getInt(CLAVE_TOTAL) ?: 0
        palmas = savedInstanceState?.getInt(CLAVE_PALMAS) ?: 0
        deteccionSolicitada = savedInstanceState?.getBoolean(CLAVE_ACTIVO) ?: false
        modoPalma = savedInstanceState?.getBoolean(CLAVE_MODO_PALMA) ?: false
        vista.selectorModo.check(if (modoPalma) R.id.modoPalma else R.id.modoProximidad)
        vista.selectorModo.addOnButtonCheckedListener { _, id, seleccionado ->
            if (seleccionado) cambiarModo(id == R.id.modoPalma)
        }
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
            if (modoPalma) palmas = 0 else acercamientos = 0
            mostrarTotal()
        }
        mostrarModo()
    }

    override fun onResume() {
        super.onResume()
        when {
            sensorSeleccionado == null -> mostrarSensorAusente()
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
        outState.putInt(CLAVE_PALMAS, palmas)
        outState.putBoolean(CLAVE_MODO_PALMA, modoPalma)
        super.onSaveInstanceState(outState)
    }

    private fun cambiarModo(usarPalma: Boolean) {
        if (modoPalma == usarPalma) return
        deteccionSolicitada = false
        detenerEscucha()
        modoPalma = usarPalma
        mostrarModo()
        if (sensorSeleccionado == null) {
            mostrarSensorAusente()
        } else {
            mostrarEstadoSinLectura(R.string.proximidad_inactivo)
        }
    }

    private fun mostrarModo() {
        vista.etiquetaLectura.setText(if (modoPalma) R.string.luz_ambiental else R.string.distancia_sensor)
        vista.notaSensor.setText(if (modoPalma) R.string.nota_palma else R.string.nota_proximidad)
        vista.etiquetaTotal.setText(if (modoPalma) R.string.palmas_detectadas else R.string.acercamientos)
        vista.reiniciar.setText(
            if (modoPalma) R.string.titulo_reiniciar_palmas else R.string.titulo_reiniciar_proximidad
        )
        mostrarTotal()
    }

    private fun iniciarEscucha() {
        val sensor = sensorSeleccionado ?: return
        if (escuchando) return

        cercaAnterior = null
        detectorPalma.reiniciar()
        escuchando = gestor?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
        if (!escuchando) {
            deteccionSolicitada = false
            mostrarEstadoSinLectura(R.string.proximidad_error)
            return
        }
        mostrarEstadoSinLectura(if (modoPalma) R.string.palma_esperando else R.string.proximidad_esperando)
    }

    private fun detenerEscucha() {
        if (escuchando) gestor?.unregisterListener(this)
        escuchando = false
        cercaAnterior = null
        detenerPulso()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!escuchando || event.sensor.type != sensorSeleccionado?.type) return
        val lectura = event.values.firstOrNull() ?: return
        if (!lectura.isFinite() || lectura < 0f) return

        if (modoPalma) {
            vista.lecturaProximidad.text = getString(R.string.valor_lux, formatoLectura.format(lectura))
            when (detectorPalma.evaluar(lectura)) {
                DetectorPalma.Estado.LUZ_INSUFICIENTE ->
                    pintarEstado(R.string.palma_poca_luz, R.color.celeste)
                DetectorPalma.Estado.DESCUBIERTO -> mostrarDeteccion(cerca = false)
                DetectorPalma.Estado.CUBIERTO -> mostrarDeteccion(cerca = true)
            }
            return
        }
        // En sensores binarios, el valor lejano equivale al alcance máximo.
        vista.lecturaProximidad.text = getString(R.string.valor_cm, formatoLectura.format(lectura))
        mostrarDeteccion(cerca = lectura < event.sensor.maximumRange)
    }

    private fun mostrarDeteccion(cerca: Boolean) {
        if (cerca == cercaAnterior) return

        // La primera lectura establece el estado. Solo contamos cada nuevo acercamiento o cobertura.
        if (cerca && cercaAnterior == false) {
            if (modoPalma) palmas++ else acercamientos++
            mostrarTotal()
            vibrar()
        }
        cercaAnterior = cerca
        val estado = when {
            modoPalma && cerca -> R.string.palma_detectada
            modoPalma -> R.string.sensor_descubierto
            cerca -> R.string.objeto_cercano
            else -> R.string.objeto_lejano
        }
        pintarEstado(estado, if (cerca) R.color.alerta else R.color.verde)
        iniciarPulso(cerca)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun mostrarSensorAusente() {
        mostrarEstadoSinLectura(if (modoPalma) R.string.luz_ausente else R.string.proximidad_ausente)
    }

    private fun mostrarEstadoSinLectura(@StringRes estado: Int) {
        pintarEstado(estado, R.color.celeste)
        vista.lecturaProximidad.setText(R.string.sin_lectura)
        vista.activar.isEnabled = sensorSeleccionado != null && !escuchando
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
        val total = if (modoPalma) palmas else acercamientos
        vista.totalAcercamientos.text = getString(R.string.total_acercamientos, total)
        vista.reiniciar.isEnabled = total > 0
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
        const val CLAVE_PALMAS = "palmas"
        const val CLAVE_MODO_PALMA = "modo_palma"
        const val CLAVE_ACTIVO = "deteccion_activa"
    }
}
