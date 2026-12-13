package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 16:0
 *Year: 2026
 */
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Clase con un valor por defecto de Kotlin: Moshi lo respeta y Gson no. */
@JsonClass(generateAdapter = true)
data class PlayerWithDefault(val name: String, val record: Int = 1000)

/**
 * Evidencia del análisis de Moshi y Gson: las dos bibliotecas leen el mismo JSON de Firebase
 * (el de `players/<uid>`) y se ve qué hace cada una cuando el JSON no es el esperado.
 * Moshi es el real de la app (`createMoshi()` y el `PlayerDto` de producción); Gson es una
 * dependencia solo de pruebas. No mide rendimiento.
 */
class MoshiVsGsonTest {

    private val moshi = createMoshi()
    private val gson = Gson()

    private fun moshiPlayer(json: String): PlayerDto? =
        moshi.adapter(PlayerDto::class.java).fromJson(json)

    private fun gsonPlayer(json: String): PlayerDto? =
        gson.fromJson(json, PlayerDto::class.java)

    @Test
    fun validJson_bothReadTheSame() {
        val json = """{"name":"Milena","record":2000}"""

        assertEquals(PlayerDto("Milena", 2000), moshiPlayer(json))
        assertEquals(PlayerDto("Milena", 2000), gsonPlayer(json))
    }

    @Test
    fun missingRecord_moshiFails_gsonInventsAZero() {
        val json = """{"name":"Milena"}"""

        assertThrows(JsonDataException::class.java) { moshiPlayer(json) }
        // Gson no falla: deja el Int en 0, un récord que nadie ha publicado.
        assertEquals(0, gsonPlayer(json)?.record)
    }

    @Test
    fun missingName_moshiFails_gsonLeavesANullInANonNullField() {
        val json = """{"record":2000}"""

        assertThrows(JsonDataException::class.java) { moshiPlayer(json) }
        // El campo es String (no nulo) en Kotlin, pero Gson lo deja en null sin avisar.
        val name: String? = gsonPlayer(json)?.name
        assertNull(name)
    }

    @Test
    fun explicitNullName_moshiFails_gsonAcceptsIt() {
        val json = """{"name":null,"record":1}"""

        assertThrows(JsonDataException::class.java) { moshiPlayer(json) }
        val name: String? = gsonPlayer(json)?.name
        assertNull(name)
    }

    @Test
    fun unknownField_bothIgnoreIt() {
        val json = """{"name":"Milena","record":2000,"foto":"x"}"""

        assertEquals(PlayerDto("Milena", 2000), moshiPlayer(json))
        assertEquals(PlayerDto("Milena", 2000), gsonPlayer(json))
    }

    @Test
    fun wrongType_bothFail_butWithDifferentExceptions() {
        val json = """{"name":"Milena","record":"muchos"}"""

        assertThrows(JsonDataException::class.java) { moshiPlayer(json) }
        assertThrows(JsonSyntaxException::class.java) { gsonPlayer(json) }
    }

    @Test
    fun kotlinDefaultValue_moshiAppliesIt_gsonIgnoresIt() {
        val json = """{"name":"Ana"}"""

        val fromMoshi = moshi.adapter(PlayerWithDefault::class.java).fromJson(json)
        val fromGson = gson.fromJson(json, PlayerWithDefault::class.java)

        assertEquals(PlayerWithDefault("Ana", 1000), fromMoshi)
        // Gson crea el objeto sin llamar al constructor de Kotlin: el valor por defecto se pierde.
        assertEquals(0, fromGson.record)
    }

    @Test
    fun objectIndexedByUid_bothReadItAsAMap() {
        val json = """{"u1":{"name":"Ana","record":1500},"u2":{"name":"Luis","record":1200}}"""
        val expected = mapOf("u1" to PlayerDto("Ana", 1500), "u2" to PlayerDto("Luis", 1200))

        val moshiType = Types.newParameterizedType(
            Map::class.java, String::class.java, PlayerDto::class.java
        )
        val fromMoshi: Map<String, PlayerDto>? =
            moshi.adapter<Map<String, PlayerDto>>(moshiType).fromJson(json)
        val gsonType = object : TypeToken<Map<String, PlayerDto>>() {}.type
        val fromGson: Map<String, PlayerDto> = gson.fromJson(json, gsonType)

        assertEquals(expected, fromMoshi)
        assertEquals(expected, fromGson)
    }

    @Test
    fun emptyObject_bothReadItAsAnEmptyMap() {
        val moshiType = Types.newParameterizedType(
            Map::class.java, String::class.java, PlayerDto::class.java
        )
        val fromMoshi: Map<String, PlayerDto>? =
            moshi.adapter<Map<String, PlayerDto>>(moshiType).fromJson("{}")
        val gsonType = object : TypeToken<Map<String, PlayerDto>>() {}.type
        val fromGson: Map<String, PlayerDto> = gson.fromJson("{}", gsonType)

        assertEquals(emptyMap<String, PlayerDto>(), fromMoshi)
        assertEquals(emptyMap<String, PlayerDto>(), fromGson)
    }

    @Test
    fun nullBody_bothReadItAsNull() {
        // Firebase devuelve null para un nodo que no existe.
        assertNull(moshiPlayer("null"))
        assertNull(gsonPlayer("null"))
    }
}