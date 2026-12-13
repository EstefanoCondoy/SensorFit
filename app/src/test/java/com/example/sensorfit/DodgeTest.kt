package com.example.sensorfit

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class DodgeTest {
    private val gyro = DetectorGiroscopio()
    private var ns = 0L

    private fun girar(z: Float, n: Int, paso: Long = 10_000_000L) {
        repeat(n) {
            ns += paso
            gyro.muestra(0f, 0f, z + 0.03f, ns)
        }
    }

    @Test
    fun calibracion_inmovil_sesgo_y_discontinuidad() {
        girar(1f, 130)
        assertFalse(gyro.calibrado)
        girar(0f, 120)
        assertTrue(gyro.calibrado)
        assertEquals(0.03f, gyro.sesgo, 0.0001f)
        girar(0.01f, 400)
        assertEquals(0f, gyro.grados, 0.001f)
        assertFalse(gyro.muestra(0f, 0f, 1f, ns))
        assertFalse(gyro.muestra(Float.NaN, 0f, 0f, ns + 1))
        girar(1f, 1, 800_000_000)
        assertFalse(gyro.calibrado)
    }

    @Test
    fun integracion_y_carriles_con_histeresis() {
        girar(0f, 100)
        girar(1f, 20)
        girar(0f, 30)
        assertEquals(-11.46f, gyro.grados, 0.1f)
        assertEquals(-1, gyro.carril)
        girar(-1f, 9)
        girar(0f, 30)
        assertEquals(-1, gyro.carril)
        girar(-1f, 5)
        girar(0f, 30)
        assertEquals(0, gyro.carril)
        girar(-1f, 15, 20_000_000)
        girar(0f, 30, 20_000_000)
        assertEquals(1, gyro.carril)
        gyro.reiniciar()
        assertEquals(0, gyro.carril)
    }

    @Test
    fun oleadas_con_escape_aviso_y_colision() {
        val gen = Generador(Random(91))
        val tipos = mutableSetOf<Tipo>()
        repeat(500) {
            val o = gen.siguiente(1 + it % 8, 0f)
            tipos.add(o.tipo)
            assertTrue(o.restante > 1f)
            assertFalse(Colisiones.toca(o, 0f))
            o.edad = o.aviso + o.vuelo
            assertTrue((-1..1).any { !Colisiones.toca(o, it.toFloat()) })
            assertTrue((-1..1).any { Colisiones.toca(o, it.toFloat()) })
            if (o.tipo == Tipo.BARRERA) assertTrue(Colisiones.toca(o, 0f))
        }
        assertEquals(4, tipos.size)
    }

    @Test
    fun vidas_fin_pausa_reinicio_y_record() {
        var guardado = 0
        val motor = DodgeGameEngine(0, { guardado = it }, Generador(Random(9)))
        motor.empezar()
        motor.listo()
        repeat(10) { motor.avanzar(0.2f, 0) }
        assertEquals(0, motor.puntos)
        repeat(20) { motor.avanzar(0.1f, 0) }
        motor.pausa()
        val puntos = motor.puntos
        repeat(80) { motor.avanzar(0.1f, 1) }
        assertEquals(puntos, motor.puntos)
        assertEquals(guardado, puntos)
        motor.recalibrar()
        motor.listo()
        repeat(2000) { motor.avanzar(0.05f, 0) }
        assertEquals(0, motor.vidas)
        assertEquals(Fase.FIN, motor.fase)
        assertTrue(motor.puntos > puntos)
        assertEquals(motor.puntos, DodgeGameEngine(guardado).record)
        motor.empezar()
        assertEquals(3, motor.vidas)
        assertEquals(0, motor.puntos)
        assertEquals(guardado, motor.record)
    }

    @Test
    fun esquivar_suma_y_aumenta_la_dificultad() {
        val motor = DodgeGameEngine(generador = Generador(Random(1)))
        motor.empezar()
        motor.listo()
        repeat(1300) {
            val o = motor.oleada
            val libre = if (o == null) 0 else (-1..1).first { !o.ocupa(it) }
            motor.avanzar(0.02f, libre)
        }
        assertEquals(3, motor.vidas)
        assertTrue(motor.nivel > 1)
        assertTrue(motor.esquivas > 0)
        assertEquals((motor.tiempo * 10).toInt() + 25 * motor.esquivas, motor.puntos)
    }
}
