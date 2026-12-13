package com.example.sensorfit

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.sensorfit.databinding.ActivityStepCounterBinding
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

class StepCounterActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var vista: ActivityStepCounterBinding
    private val gestor by lazy { getSystemService(SensorManager::class.java) }
    private val acelerometro by lazy { gestor?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    private val preferencias by lazy { getSharedPreferences("pasos_diarios", MODE_PRIVATE) }
    private val detector = DetectorPasos()
    private val locale = Locale.forLanguageTag("es-EC")
    private val enteros = NumberFormat.getIntegerInstance(locale)
    private lateinit var fechaConteo: LocalDate
    private var pasos = 0
    private var conteoSolicitado = false
    private var escuchando = false
    private var ultimaLecturaMostradaNs = 0L
    private var animacionCaminata: ObjectAnimator? = null

    private val cambioDeFecha = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            actualizarDia()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vista = ActivityStepCounterBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)

        fechaConteo = LocalDate.now()
        if (preferencias.getString(CLAVE_FECHA, null) == fechaConteo.toString()) {
            pasos = preferencias.getInt(CLAVE_PASOS, 0)
        }
        conteoSolicitado = savedInstanceState?.getBoolean(CLAVE_ACTIVO) ?: false
        vista.progresoMeta.max = META_PASOS
        vista.volver.setOnClickListener { finish() }
        vista.iniciar.setOnClickListener {
            conteoSolicitado = true
            iniciarEscucha()
        }
        vista.pausar.setOnClickListener {
            conteoSolicitado = false
            detenerEscucha()
            mostrarControles(R.string.pasos_pausado)
        }
        vista.reiniciar.setOnClickListener {
            fechaConteo = LocalDate.now()
            pasos = 0
            detector.reiniciar()
            guardarPasos()
            mostrarProgreso(animar = false)
        }
        mostrarProgreso(animar = false)
    }

    override fun onResume() {
        super.onResume()
        val filtroFecha = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, cambioDeFecha, filtroFecha, ContextCompat.RECEIVER_NOT_EXPORTED)
        actualizarDia()
        when {
            acelerometro == null -> mostrarControles(R.string.acelerometro_ausente)
            conteoSolicitado -> iniciarEscucha()
            else -> mostrarControles(R.string.pasos_pausado)
        }
    }

    override fun onPause() {
        detenerEscucha()
        unregisterReceiver(cambioDeFecha)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(CLAVE_ACTIVO, conteoSolicitado)
        super.onSaveInstanceState(outState)
    }

    private fun iniciarEscucha() {
        val sensor = acelerometro ?: return
        if (escuchando) return

        detector.reiniciar()
        ultimaLecturaMostradaNs = 0L
        // Un periodo de 20 ms permite analizar la marcha sin solicitar altas frecuencias.
        escuchando = gestor?.registerListener(this, sensor, PERIODO_LECTURA_US) == true
        if (!escuchando) {
            conteoSolicitado = false
            mostrarControles(R.string.acelerometro_error)
            return
        }
        mostrarControles(R.string.pasos_activo)
        if (!ValueAnimator.areAnimatorsEnabled()) return

        val desplazamiento = 4f * resources.displayMetrics.density
        animacionCaminata = ObjectAnimator.ofFloat(
            vista.iconoCaminata, View.TRANSLATION_Y, 0f, -desplazamiento
        ).apply {
            duration = 380
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun detenerEscucha() {
        if (escuchando) gestor?.unregisterListener(this)
        escuchando = false
        animacionCaminata?.cancel()
        animacionCaminata = null
        vista.iconoCaminata.translationY = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!escuchando || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val (x, y, z) = event.values
        if (event.timestamp - ultimaLecturaMostradaNs >= INTERVALO_PANTALLA_NS) {
            vista.ejeX.text = formatearDecimal(x)
            vista.ejeY.text = formatearDecimal(y)
            vista.ejeZ.text = formatearDecimal(z)
            ultimaLecturaMostradaNs = event.timestamp
        }
        if (detector.detectar(x, y, z, event.timestamp)) {
            actualizarDia()
            pasos++
            guardarPasos()
            mostrarProgreso()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun actualizarDia() {
        val hoy = LocalDate.now()
        if (hoy == fechaConteo) return
        fechaConteo = hoy
        pasos = 0
        guardarPasos()
        mostrarProgreso(animar = false)
    }

    private fun guardarPasos() {
        // Fecha y total se guardan juntos para recuperar los pasos del día al abrir la app.
        preferencias.edit()
            .putString(CLAVE_FECHA, fechaConteo.toString())
            .putInt(CLAVE_PASOS, pasos)
            .apply()
    }

    private fun mostrarProgreso(animar: Boolean = true) {
        val porcentaje = pasos * 100L / META_PASOS
        val porcentajeVisible = minOf(porcentaje, 100).toInt()
        vista.totalPasos.text = enteros.format(pasos.toLong())
        vista.progresoMeta.setProgressCompat(minOf(pasos, META_PASOS), animar)
        vista.porcentajeMeta.text = getString(R.string.porcentaje_meta, porcentaje)
        vista.progresoMeta.contentDescription = getString(R.string.progreso_accesible, porcentajeVisible)
        vista.distancia.text = getString(R.string.valor_km, formatearDecimal(pasos * METROS_POR_PASO / 1000))
        vista.calorias.text = getString(R.string.valor_kcal, formatearDecimal(pasos * CALORIAS_POR_PASO, 1))
        vista.reiniciar.isEnabled = pasos > 0
    }

    private fun mostrarControles(@StringRes estado: Int) {
        vista.estadoPasos.setText(estado)
        vista.iniciar.isEnabled = acelerometro != null && !escuchando
        vista.pausar.isEnabled = escuchando
    }

    private fun formatearDecimal(valor: Number, decimales: Int = 2): String =
        String.format(locale, "%.${decimales}f", valor)

    private companion object {
        const val META_PASOS = 10_000
        const val METROS_POR_PASO = 0.75
        const val CALORIAS_POR_PASO = 0.04
        const val PERIODO_LECTURA_US = 20_000
        const val INTERVALO_PANTALLA_NS = 125_000_000L
        const val CLAVE_FECHA = "fecha"
        const val CLAVE_PASOS = "cantidad"
        const val CLAVE_ACTIVO = "conteo_activo"
    }
}
