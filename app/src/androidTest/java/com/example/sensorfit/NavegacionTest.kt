package com.example.sensorfit

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavegacionTest {
    @Test
    fun abre_los_tres_modulos_consulta_sus_datos_y_regresa() {
        ActivityScenario.launch(MainActivity::class.java).use {
            for (tarjeta in listOf(R.id.tarjeta0, R.id.tarjeta1, R.id.tarjeta2)) {
                onView(withId(tarjeta)).perform(scrollTo(), click())
                onView(withId(R.id.datos)).perform(scrollTo(), click())
                onView(withId(R.id.panel)).perform(scrollTo()).check(matches(isDisplayed()))
                pressBack()
                onView(withId(tarjeta)).check(matches(isDisplayed()))
            }
        }
    }
}
