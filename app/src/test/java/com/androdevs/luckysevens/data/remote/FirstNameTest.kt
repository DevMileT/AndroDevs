package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:0
 *Year: 2026
 */
import org.junit.Assert.assertEquals
import org.junit.Test

/** Prueba de PC de la función que saca el nombre de pila (D-25, RF-29). */
class FirstNameTest {

    @Test
    fun fullName_returnsFirstWord() {
        assertEquals("Milena", firstNameOf("Milena García"))
    }

    @Test
    fun surroundingSpaces_areIgnored() {
        assertEquals("Emanuel", firstNameOf("  Emanuel  "))
    }

    @Test
    fun singleWord_isKept() {
        assertEquals("Emanuel", firstNameOf("Emanuel"))
    }

    @Test
    fun nullEmptyOrBlank_returnsDefaultName() {
        assertEquals(DEFAULT_PLAYER_NAME, firstNameOf(null))
        assertEquals(DEFAULT_PLAYER_NAME, firstNameOf(""))
        assertEquals(DEFAULT_PLAYER_NAME, firstNameOf("   "))
    }
}