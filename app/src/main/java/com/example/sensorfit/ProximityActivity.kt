package com.example.sensorfit

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.sensorfit.databinding.ActivityProximityBinding

class ProximityActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var vista: ActivityProximityBinding
    private val gestor by lazy { getSystemService(SensorManager::class.java) }
    private val proximidad by lazy { gestor?.getDefaultSensor(Sensor.TYPE_PROXIMITY) }
    private val luz by lazy { gestor?.getDefaultSensor(Sensor.TYPE_LIGHT) }
    private val palma = DetectorPalma()
    private var ambiente = DetectorAmbiente()
    private var mascota = PetStateMachine()
    private var fuente = Fuente.NINGUNA
    private var solicitado = true
    private var usaLuz = false
    private var usaProximidad = false
    private var cm: Float? = null
    private var lux: Float? = null
    private var cerca: Boolean? = null
    private var marcaLuz = -1L
    private var marcaProx = -1L
    private var sombra = DetectorPalma.Estado.LUZ_INSUFICIENTE
    private val activo
        get() = fuente != Fuente.NINGUNA

    private val ahora
        get() = SystemClock.elapsedRealtime()

    private val reloj =
        object : Runnable {
            override fun run() {
                if (!activo) return
                mostrar()
                vista.root.postDelayed(this, 100)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vista = ActivityProximityBinding.inflate(layoutInflater)
        mostrarPantalla(vista.root)
        savedInstanceState?.run {
            solicitado = getBoolean("activo")
            ambiente.noche = getBoolean("noche")
            mascota = PetStateMachine(getInt("total"), getInt("felicidad"), getBoolean("calmado"))
        }
        vista.root.desplegable(vista.datos, vista.panel, ::mostrar)
        vista.volver.setOnClickListener { finish() }
        vista.palma.isChecked =
            proximidad == null || savedInstanceState?.getBoolean("palma") == true
        vista.palma.isEnabled = proximidad != null && luz != null
        vista.palma.setOnCheckedChangeListener { _, _ ->
            if (activo) {
                detener()
                iniciar()
            }
        }
        vista.activar.isEnabled = proximidad != null || luz != null
        vista.activar.setOnClickListener {
            solicitado = !activo
            if (solicitado) iniciar()
            else {
                detener()
                mostrar()
            }
        }
        vista.reiniciar.setOnClickListener {
            mascota.caricias = 0
            mascota.felicidad = 35
            mostrar()
        }
    }

    override fun onResume() {
        super.onResume()
        if (solicitado) iniciar() else mostrar()
    }

    override fun onPause() {
        detener()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("activo", solicitado)
        outState.putBoolean("palma", vista.palma.isChecked)
        outState.putBoolean("noche", ambiente.noche)
        outState.putBoolean("calmado", mascota.calmado)
        outState.putInt("total", mascota.caricias)
        outState.putInt("felicidad", mascota.felicidad)
        super.onSaveInstanceState(outState)
    }

    private fun iniciar() {
        if (activo) return
        fun registrar(sensor: Sensor?) =
            sensor != null &&
                gestor?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
        usaProximidad = registrar(proximidad)
        usaLuz = registrar(luz)
        fuente = Fuente.elegir(usaProximidad, usaLuz, vista.palma.isChecked)
        ambiente = DetectorAmbiente(noche = usaLuz && ambiente.noche)
        mascota.iniciar(ahora, ambiente.noche)
        palma.reiniciar()
        sombra = DetectorPalma.Estado.LUZ_INSUFICIENTE
        vista.mascota.animar = activo
        if (activo) reloj.run() else mostrar()
    }

    private fun detener() {
        gestor?.unregisterListener(this)
        vista.root.removeCallbacks(reloj)
        vista.mascota.animar = false
        fuente = Fuente.NINGUNA
        cm = null
        lux = null
        cerca = null
        marcaLuz = -1
        marcaProx = -1
        usaLuz = false
        usaProximidad = false
    }

    private fun cubierta() = cerca == true || (fuente == Fuente.PALMA && mascota.cerca == true)

    override fun onSensorChanged(event: SensorEvent) {
        val valor = event.values.firstOrNull() ?: return
        if (!activo || valor < 0f || !valor.isFinite()) return
        val ns = event.timestamp
        val contacto =
            when (event.sensor.type) {
                Sensor.TYPE_PROXIMITY -> {
                    if (!usaProximidad || ns <= marcaProx) return
                    marcaProx = ns
                    cm = valor
                    cerca = valor < minOf(5f, event.sensor.maximumRange)
                    if (fuente == Fuente.PROXIMIDAD) cerca else null
                }
                Sensor.TYPE_LIGHT -> {
                    if (!usaLuz || ns <= marcaLuz) return
                    marcaLuz = ns
                    lux = valor
                    sombra = palma.evaluar(valor)
                    if (fuente == Fuente.PALMA && sombra != DetectorPalma.Estado.LUZ_INSUFICIENTE)
                        sombra == DetectorPalma.Estado.CUBIERTO
                    else null
                }
                else -> return
            }
        if (contacto != null && mascota.mano(contacto, ahora)) pulso(35)
        if (cubierta()) ambiente.actualizar(lux, true, ahora)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun mostrar() =
        with(vista) {
            val ms = ahora
            val noche = ambiente.actualizar(lux, cubierta(), ms)
            val estado =
                if (activo) this@ProximityActivity.mascota.estado(ms, noche) else Emocion.NEUTRAL
            val perro = this@ProximityActivity.mascota
            mascota.emocion = estado
            mascota.contacto = activo && perro.cerca == true
            mascota.noche = noche
            if (!activo) mascota.invalidate()
            val contexto =
                when {
                    !usaLuz -> "Escena fija"
                    lux == null -> "Midiendo luz"
                    noche -> "Ambiente oscuro"
                    else -> "Ambiente claro"
                }
            emocion.actualizarTexto(getString(R.string.disponibilidad, estado.nombre, contexto))
            val consejo =
                when {
                    !activar.isEnabled -> "No hay sensores compatibles en este dispositivo."
                    !activo && solicitado ->
                        "No se pudieron activar los sensores. Vuelve a intentarlo."
                    !activo -> "Activa los sensores para interactuar con Milo."
                    fuente == Fuente.PALMA ->
                        when (sombra) {
                            DetectorPalma.Estado.CUBIERTO ->
                                "Palma detectada con luz. Retira la mano para repetir."
                            DetectorPalma.Estado.DESCUBIERTO ->
                                "Palma por luz · Cubre el sensor con la mano."
                            else -> "Palma por luz · Deja el sensor libre con suficiente luz."
                        }
                    perro.cerca == true -> "Proximidad · Retira la mano para terminar la caricia."
                    else -> "Proximidad · Acerca la mano a la parte superior del teléfono."
                }
            instruccion.actualizarTexto(consejo)
            total.actualizarTexto(getString(R.string.balance, perro.felicidad, perro.caricias))
            if (felicidad.progress != perro.felicidad)
                felicidad.setProgressCompat(perro.felicidad, activo)
            activar.actualizarTexto(if (activo) R.string.desactivar else R.string.activar)
            reiniciar.isEnabled = perro.caricias > 0
            if (panel.isVisible || !activo) {
                val distancia =
                    when (cerca) {
                        true -> "Cercano"
                        false -> "Lejano"
                        null -> "Sin lectura"
                    }
                val palmaTexto =
                    when {
                        !usaLuz -> "Sin lectura"
                        sombra == DetectorPalma.Estado.CUBIERTO -> "Cubierto"
                        sombra == DetectorPalma.Estado.DESCUBIERTO -> "Descubierto"
                        else -> "Falta luz"
                    }
                lecturas.actualizarTexto(
                    listOf(
                            disponibilidad(R.string.proximidad, proximidad != null),
                            "$distancia · ${cm.lectura()} cm",
                            disponibilidad(R.string.luz, luz != null),
                            "${lux.lectura()} lx · $contexto",
                            "Palma por luz · $palmaTexto",
                            "Interacciones · ${perro.caricias}",
                        )
                        .joinToString("\n")
                )
            }
        }
}
