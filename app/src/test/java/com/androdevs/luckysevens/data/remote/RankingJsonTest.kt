package com.androdevs.luckysevens.data.remote

import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de PC de la lectura del JSON del ranking con Moshi y del orden del top 10. */
class RankingJsonTest {

    private val moshi = createMoshi()
    private val playerAdapter = moshi.adapter(PlayerDto::class.java)
    private val mapAdapter = moshi.adapter<Map<String, PlayerDto>>(
        Types.newParameterizedType(Map::class.java, String::class.java, PlayerDto::class.java)
    )

    @Test
    fun player_isReadFromJson() {
        val player = playerAdapter.fromJson("""{"name":"Milena","record":2000}""")
        assertEquals(PlayerDto("Milena", 2000), player)
    }

    @Test
    fun player_isWrittenToJson() {
        assertEquals(
            """{"name":"Milena","record":2000}""",
            playerAdapter.toJson(PlayerDto("Milena", 2000))
        )
    }

    @Test
    fun nullBody_isReadAsNull() {
        // Firebase devuelve null para una entrada que no existe.
        assertNull(playerAdapter.fromJson("null"))
        assertNull(mapAdapter.fromJson("null"))
    }

    @Test
    fun ranking_isReadAsMapByUid() {
        val map = mapAdapter.fromJson(
            """{"u1":{"name":"Milena","record":2000},"u2":{"name":"Emanuel","record":1500}}"""
        )
        assertEquals(2, map?.size)
        assertEquals(PlayerDto("Emanuel", 1500), map?.get("u2"))
    }

    @Test
    fun rankingFrom_sortsDescendingByRecord() {
        val players = mapOf(
            "a" to PlayerDto("Ana", 1200),
            "b" to PlayerDto("Beto", 3000),
            "c" to PlayerDto("Carla", 2000)
        )

        val ranking = rankingFrom(players)

        assertEquals(listOf("Beto", "Carla", "Ana"), ranking.map { it.name })
        assertEquals("b", ranking.first().uid)
    }

    @Test
    fun rankingFrom_keepsOnlyTen() {
        val players = (1..12).associate { "u$it" to PlayerDto("J$it", 1000 + it) }

        val ranking = rankingFrom(players)

        assertEquals(10, ranking.size)
        assertEquals(1012, ranking.first().record)
        assertEquals(1003, ranking.last().record)
    }

    @Test
    fun rankingFrom_nullOrEmpty_isEmptyList() {
        assertTrue(rankingFrom(null).isEmpty())
        assertTrue(rankingFrom(emptyMap()).isEmpty())
    }
}