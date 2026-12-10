package com.androdevs.luckysevens.data

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 10/12/2026 at 23:0
 *Year: 2026
 */

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba la preferencia del aviso de privacidad online. Se ejecuta en el móvil.
 * Usa el archivo real de preferencias, así que restaura el valor original al terminar.
 */
@RunWith(AndroidJUnit4::class)
class AppPreferencesTest {

    private lateinit var prefs: AppPreferences
    private var originalValue = false

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        prefs = AppPreferences(context)
        originalValue = prefs.onlinePrivacySeen
    }

    @After
    fun tearDown() {
        prefs.onlinePrivacySeen = originalValue
    }

    @Test
    fun onlinePrivacySeen_canBeSetAndReadBack() {
        prefs.onlinePrivacySeen = false
        assertFalse(prefs.onlinePrivacySeen)
        prefs.onlinePrivacySeen = true
        assertTrue(prefs.onlinePrivacySeen)
    }
}