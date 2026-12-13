package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:2
 *Year: 2026
 */

import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.domain.PlayerEntry
import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.RemoteException
import com.androdevs.luckysevens.domain.SessionState
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import retrofit2.Response
import java.io.IOException

/** Nombre que se publica si la cuenta de Google no tiene nombre. */
const val DEFAULT_PLAYER_NAME = "Jugador"

// Cifras de las reglas de seguridad de Firebase: si cambian allí, hay que cambiarlas aquí.
private const val MAX_NAME_LENGTH = 20
private const val RECORD_MAX = 1_000_000
private const val TOP_LIMIT = 10
// El valor de orderBy lleva las comillas dobles incluidas.
private const val RECORD_ORDER = "\"record\""

/** Lo que hace falta de la sesión para llamar al ranking. */
private class UserInfo(val uid: String, val name: String, val token: String)

/**
 * Funciones online con Firebase. La sesión va por el SDK de Auth; el ranking, por Retrofit y Moshi.
 * Firebase avisa con callbacks; aquí se convierten en Single y Completable para que el
 * ViewModel los use igual que los de GameRepository.
 */
class OnlineRepositoryImpl(
    private val rankingApi: RankingApi,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : OnlineRepository {

    override fun observeSessionOnce(): Single<SessionState> =
        Single.create { emitter ->
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                emitter.onSuccess(toSessionState(firebaseAuth.currentUser))
            }
            // Al terminar el ticket (o cancelarse) se quita el oyente: solo interesa la primera respuesta.
            emitter.setCancellable { auth.removeAuthStateListener(listener) }
            auth.addAuthStateListener(listener)
        }

    override fun signInWithGoogleToken(idToken: String): Completable =
        Completable.create { emitter ->
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            auth.signInWithCredential(credential)
                .addOnSuccessListener { emitter.onComplete() }
                .addOnFailureListener { error -> emitter.tryOnError(toRemoteException(error)) }
        }

    override fun signOut(): Completable =
        Completable.fromAction { auth.signOut() }

    override fun loadRanking(localRecord: Int): Single<List<PlayerEntry>> =
        currentUserInfo()
            .flatMap { user ->
                publishRecordIfHigher(user, localRecord)
                    // defer: el top 10 se pide cuando la publicación ya ha terminado.
                    .andThen(
                        Single.defer {
                            rankingApi.getTopPlayers(RECORD_ORDER, TOP_LIMIT, user.token)
                        }
                    )
            }
            .map { response ->
                checkSuccess(response)
                rankingFrom(response.body())
            }
            .onErrorResumeNext { error ->
                Single.error<List<PlayerEntry>>(toRemoteException(error))
            }

    /** Usuario actual con un token válido. Sin usuario o sin token: NO_SESSION. */
    private fun currentUserInfo(): Single<UserInfo> =
        Single.create { emitter ->
            val user = auth.currentUser
            if (user == null) {
                emitter.tryOnError(RemoteException(RemoteError.NO_SESSION))
                return@create
            }
            // false: usa el token guardado y solo lo renueva si ha caducado.
            user.getIdToken(false)
                .addOnSuccessListener { result ->
                    val token = result.token
                    if (token == null) {
                        emitter.tryOnError(RemoteException(RemoteError.NO_SESSION))
                    } else {
                        emitter.onSuccess(UserInfo(user.uid, firstNameOf(user.displayName), token))
                    }
                }
                .addOnFailureListener { error -> emitter.tryOnError(toRemoteException(error)) }
        }

    /**
     * Lee la entrada propia y la publica solo si no existe o si el récord local es mayor.
     * Leer antes evita que la regla "el récord no baja" rechace la publicación tras reinstalar.
     */
    private fun publishRecordIfHigher(user: UserInfo, localRecord: Int): Completable =
        rankingApi.getPlayer(user.uid, user.token)
            .flatMapCompletable { response ->
                checkSuccess(response)
                val remote = response.body()
                val record = minOf(localRecord, RECORD_MAX)
                if (remote == null || record > remote.record) {
                    val player = PlayerDto(user.name.take(MAX_NAME_LENGTH), record)
                    rankingApi.putPlayer(user.uid, user.token, player)
                        .flatMapCompletable { putResponse ->
                            checkSuccess(putResponse)
                            Completable.complete()
                        }
                } else {
                    Completable.complete()
                }
            }

    /** Un código HTTP que no es de éxito se convierte en RemoteException. */
    private fun checkSuccess(response: Response<*>) {
        if (response.isSuccessful) return
        // Con token enviado, 401 o 403 significa que las reglas rechazaron la operación.
        val error = if (response.code() == 401 || response.code() == 403) {
            RemoteError.REJECTED
        } else {
            RemoteError.OTHER
        }
        throw RemoteException(error)
    }

    private fun toSessionState(user: FirebaseUser?): SessionState =
        if (user == null) {
            SessionState.SignedOut
        } else {
            SessionState.SignedIn(uid = user.uid, name = firstNameOf(user.displayName))
        }
}

/** Nombre de pila: la primera palabra del nombre de la cuenta, o "Jugador" si no hay. */
internal fun firstNameOf(displayName: String?): String =
    displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() } ?: DEFAULT_PLAYER_NAME

/**
 * Convierte la respuesta del top 10 en filas ordenadas de mayor a menor récord, como mucho
 * diez. No se confía en el orden de las claves del servidor. Un cuerpo null es lista vacía.
 */
internal fun rankingFrom(players: Map<String, PlayerDto>?): List<PlayerEntry> =
    (players ?: emptyMap())
        .map { (uid, player) -> PlayerEntry(uid, player.name, player.record) }
        .sortedByDescending { it.record }
        .take(TOP_LIMIT)

/** Traduce un fallo a uno de los cuatro tipos. */
internal fun toRemoteException(error: Throwable): RemoteException = when (error) {
    is RemoteException -> error
    // Sin red, DNS o tiempo agotado.
    is FirebaseNetworkException, is IOException -> RemoteException(RemoteError.NO_CONNECTION, error)
    else -> RemoteException(RemoteError.OTHER, error)
}