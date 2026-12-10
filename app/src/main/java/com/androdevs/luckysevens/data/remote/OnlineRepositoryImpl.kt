package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:2
 *Year: 2026
 */

import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.RemoteException
import com.androdevs.luckysevens.domain.SessionState
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single

/** Nombre que se publica si la cuenta de Google no tiene nombre (RF-29). */
const val DEFAULT_PLAYER_NAME = "Jugador"

/**
 * Funciones online con Firebase. Por ahora solo la sesión (Fase 4).
 * Firebase avisa con callbacks; aquí se convierten en Single y Completable para que el
 * ViewModel los use igual que los de GameRepository.
 */
class OnlineRepositoryImpl(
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

    private fun toSessionState(user: FirebaseUser?): SessionState =
        if (user == null) {
            SessionState.SignedOut
        } else {
            SessionState.SignedIn(uid = user.uid, name = firstNameOf(user.displayName))
        }
}

/** Nombre de pila: la primera palabra del nombre de la cuenta, o "Jugador" si no hay (D-25, RF-29). */
internal fun firstNameOf(displayName: String?): String =
    displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() } ?: DEFAULT_PLAYER_NAME

/** Traduce un fallo del SDK a uno de los cuatro tipos de D-38. */
internal fun toRemoteException(error: Throwable): RemoteException = when (error) {
    is RemoteException -> error
    is FirebaseNetworkException -> RemoteException(RemoteError.NO_CONNECTION, error)
    else -> RemoteException(RemoteError.OTHER, error)
}