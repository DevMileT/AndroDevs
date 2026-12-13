package com.androdevs.luckysevens.data.remote


/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 14:3
 *Year: 2026
 */

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.lang.reflect.Type

// Dirección de la Realtime Database (no es un secreto: la protegen las reglas de seguridad).
internal const val DATABASE_URL =
    "https://lucky-sevens-androdevs-default-rtdb.europe-west1.firebasedatabase.app/"

/** Una entrada de `players/<uid>` tal como está en el JSON. */
@JsonClass(generateAdapter = true)
data class PlayerDto(
    val name: String,
    val record: Int
)

/**
 * Las peticiones REST al ranking. Retrofit genera el código a partir de estas anotaciones.
 * El token del jugador va como parámetro `auth` de cada llamada. Se devuelve `Response` para
 * poder ver el código HTTP (por ejemplo, 401 cuando las reglas rechazan) y porque una entrada
 * que no existe llega como `null`.
 */
interface RankingApi {

    /** Entrada propia. El cuerpo es null si todavía no existe. */
    @GET("players/{uid}.json")
    fun getPlayer(
        @Path("uid") uid: String,
        @Query("auth") token: String
    ): Single<Response<PlayerDto>>

    /** Publica la entrada propia (nombre y récord). */
    @PUT("players/{uid}.json")
    fun putPlayer(
        @Path("uid") uid: String,
        @Query("auth") token: String,
        @Body player: PlayerDto
    ): Single<Response<PlayerDto>>

    /** Los mejores por récord. La respuesta es un objeto indexado por uid, no una lista. */
    @GET("players.json")
    fun getTopPlayers(
        @Query("orderBy") orderBy: String,
        @Query("limitToLast") limit: Int,
        @Query("auth") token: String
    ): Single<Response<Map<String, PlayerDto>>>
}

/**
 * Envuelve cada adaptador de Moshi con nullSafe(): un JSON `null` se lee como null en lugar
 * de fallar. Firebase devuelve `null` para un nodo que no existe.
 */
private class NullSafeAdapterFactory : JsonAdapter.Factory {
    override fun create(
        type: Type,
        annotations: MutableSet<out Annotation>,
        moshi: Moshi
    ): JsonAdapter<*>? = moshi.nextAdapter<Any>(this, type, annotations).nullSafe()
}

/** Moshi con los adaptadores generados por KSP. Se comparte con las pruebas. */
internal fun createMoshi(): Moshi = Moshi.Builder()
    .add(NullSafeAdapterFactory())
    .build()

/** Crea el cliente de Retrofit del ranking: Moshi para el JSON y RxJava 3 para devolver Single. */
fun createRankingApi(): RankingApi = Retrofit.Builder()
    .baseUrl(DATABASE_URL)
    .addConverterFactory(MoshiConverterFactory.create(createMoshi()))
    .addCallAdapterFactory(RxJava3CallAdapterFactory.createWithScheduler(Schedulers.io()))
    .build()
    .create(RankingApi::class.java)