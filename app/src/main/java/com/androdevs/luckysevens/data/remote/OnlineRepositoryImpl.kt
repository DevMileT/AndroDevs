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
import com.androdevs.luckysevens.domain.LastClaim
import com.androdevs.luckysevens.domain.Pot
import com.androdevs.luckysevens.domain.PotConstants
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import com.androdevs.luckysevens.domain.ClaimResult
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction

/** Nombre que se publica si la cuenta de Google no tiene nombre. */
const val DEFAULT_PLAYER_NAME = "Jugador"

// Cifras de las reglas de seguridad de Firebase: si cambian allí, hay que cambiarlas aquí.
private const val MAX_NAME_LENGTH = 20
private const val RECORD_MAX = 1_000_000
private const val TOP_LIMIT = 10
// Segundos que se espera la lectura del bote antes de darla por "sin conexión".
private const val POT_TIMEOUT_SECONDS = 10L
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
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance(DATABASE_URL)
) : OnlineRepository {

    // El nodo del bote. El bote va por el SDK de Firebase y no por Retrofit (aportar y cobrar
    // necesitan operaciones atómicas en el servidor).
    private val potRef: DatabaseReference by lazy { database.getReference("pot") }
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
    override fun getPot(): Single<Pot> =
        Single.create<Pot> { emitter ->
            potRef.get()
                .addOnSuccessListener { snapshot ->
                    val pot = potFrom(snapshot)
                    if (pot == null) {
                        emitter.tryOnError(RemoteException(RemoteError.OTHER))
                    } else {
                        emitter.onSuccess(pot)
                    }
                }
                .addOnFailureListener { error -> emitter.tryOnError(toRemoteException(error)) }
        }
            // Sin conexión, get() puede quedarse esperando sin fallar: pasado el tiempo se da
            // por "sin conexión" y el jugador puede reintentar.
            .timeout(POT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            // El tiempo agotado y cualquier otro fallo llegan al ViewModel como RemoteException.
            .onErrorResumeNext { error ->
                Single.error<Pot>(toRemoteException(error))
            }

    override fun addToPot(): Completable =
        Completable.create { emitter ->
            // Sin sesión no se aporta (las reglas lo rechazarían): no es un error.
            if (auth.currentUser == null) {
                emitter.onComplete()
                return@create
            }
            // increment lo aplica el servidor: dos jugadores a la vez suman los dos, sin conflictos.
            potRef.child("amount")
                .setValue(ServerValue.increment(PotConstants.CONTRIBUTION.toLong()))
                .addOnSuccessListener { emitter.onComplete() }
                .addOnFailureListener { error -> emitter.tryOnError(toRemoteException(error)) }
        }
    override fun claimPot(): Single<ClaimResult> =
        // Lectura previa con tiempo límite: sin conexión falla rápido (CA-68).
        getPot().flatMap { pot ->
            val user = auth.currentUser
            when {
                user == null ->
                    Single.error<ClaimResult>(RemoteException(RemoteError.NO_SESSION))
                // Ya no llega al mínimo: otro cobró antes. No hace falta lanzar la transacción.
                pot.amount < PotConstants.MIN_CLAIM ->
                    Single.just<ClaimResult>(ClaimResult.AlreadyClaimed)
                else -> runClaimTransaction(user.uid, firstNameOf(user.displayName))
            }
        }

    /**
     * La transacción NO lleva tiempo límite: si el cliente la abandonara y el servidor la
     * aceptara después, el bote se reiniciaría sin que el jugador recibiera las monedas.
     * El handler puede ejecutarse varias veces: solo calcula y escribe.
     */
    private fun runClaimTransaction(uid: String, name: String): Single<ClaimResult> =
        Single.create<ClaimResult> { emitter ->
            potRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val amount = currentData.child("amount").getValue(Int::class.javaObjectType)
                    // Primera ejecución sin datos en caché: se devuelve tal cual y Firebase
                    // la repite con el valor real del servidor.
                        ?: return Transaction.success(currentData)
                    val written = potAfterClaim(amount, uid, name)
                        ?: return Transaction.abort() // ya no llega al mínimo
                    currentData.value = written
                    return Transaction.success(currentData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {
                    when {
                        error != null -> emitter.tryOnError(toRemoteException(error.toException()))
                        !committed -> emitter.onSuccess(ClaimResult.AlreadyClaimed)
                        else -> {
                            // Solo se da por cobrado si el servidor confirma un lastClaim MÍO.
                            val claim = currentData?.child("lastClaim")
                            val claimedUid = claim?.child("uid")?.getValue(String::class.java)
                            val claimed = claim?.child("amount")?.getValue(Int::class.javaObjectType)
                            if (claimedUid == uid && claimed != null) {
                                emitter.onSuccess(ClaimResult.Claimed(claimed))
                            } else {
                                emitter.tryOnError(RemoteException(RemoteError.OTHER))
                            }
                        }
                    }
                }
            })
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
    is FirebaseNetworkException, is IOException, is TimeoutException ->
        RemoteException(RemoteError.NO_CONNECTION, error)
    is DatabaseException -> RemoteException(databaseErrorType(error), error)
    else -> RemoteException(RemoteError.OTHER, error)
}

/**
 * Realtime Database avisa de sus fallos con un DatabaseException y un texto. Se reconoce por el
 * texto (sin verificar en el móvil): si no lo reconoce, el fallo cuenta como OTHER y el
 * jugador puede reintentar igualmente.
 */
private fun databaseErrorType(error: DatabaseException): RemoteError {
    val message = error.message.orEmpty().lowercase()
    return when {
        "permission" in message -> RemoteError.REJECTED
        "offline" in message || "network" in message -> RemoteError.NO_CONNECTION
        else -> RemoteError.OTHER
    }
}

/** Convierte lo leído en `pot` en un Pot. Sin importe (nodo mal formado) devuelve null. */
internal fun potFrom(snapshot: DataSnapshot): Pot? {
    val amount = snapshot.child("amount").getValue(Int::class.javaObjectType) ?: return null
    val claim = snapshot.child("lastClaim")
    val lastClaim = if (claim.exists()) {
        val uid = claim.child("uid").getValue(String::class.java)
        val name = claim.child("name").getValue(String::class.java)
        val claimed = claim.child("amount").getValue(Int::class.javaObjectType)
        if (uid != null && name != null && claimed != null) LastClaim(uid, name, claimed) else null
    } else {
        null
    }
    return Pot(amount, lastClaim)
}
/**
 * Lo que escribe un cobro en `pot`, o null si el importe no llega al mínimo. Cumple las
 * reglas de Firebase: amount = BASE y lastClaim con uid, nombre e importe cobrado.
 */
internal fun potAfterClaim(currentAmount: Int, uid: String, name: String): Map<String, Any>? {
    if (currentAmount < PotConstants.MIN_CLAIM) return null
    return mapOf(
        "amount" to PotConstants.BASE,
        "lastClaim" to mapOf(
            "uid" to uid,
            "name" to name.take(MAX_NAME_LENGTH),
            "amount" to currentAmount
        )
    )
}