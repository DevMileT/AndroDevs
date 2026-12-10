package com.androdevs.luckysevens

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 10/12/2026 at 13:0
 *Year: 2026
 */
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Test

// Clase de ejemplo (temporal): imita una entrada del ranking.
// La anotación le dice a KSP que genere el adaptador al compilar.
@JsonClass(generateAdapter = true)
data class SmokePlayer(val name: String, val record: Int)

class MoshiKspSmokeTest {

    @Test
    fun moshiConKspLeeUnJugador() {
        // Moshi sin reflexión: solo puede funcionar si el adaptador generado existe.
        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter(SmokePlayer::class.java)

        val jugador = adapter.fromJson("""{"name":"Milena","record":2000}""")

        assertEquals(SmokePlayer("Milena", 2000), jugador)
    }
}