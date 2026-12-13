package com.androdevs.luckysevens.domain

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:0
 *Year: 2026
 */
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single

/**
 * Funciones online. El ViewModel solo conoce esta interfaz; la implementación con Firebase
 * vive en la capa de datos.
 *
 * Igual que GameRepository, quien llame debe añadir observeOn(AndroidSchedulers.mainThread()).
 * Los fallos llegan como RemoteException (D-38).
 */
interface OnlineRepository {

    /**
     * Espera la primera respuesta de Firebase Auth y dice si hay sesión. Al arrancar,
     * Auth recupera la sesión guardada y no es instantáneo: preguntar demasiado pronto podría
     * decir "sin sesión" a quien ya la tenía.
     */
    fun observeSessionOnce(): Single<SessionState>

    /** Cambia el token de Google (la ventana de cuentas) por una sesión de Firebase. */
    fun signInWithGoogleToken(idToken: String): Completable

    /** Cierra la sesión. No toca los datos locales ni lo ya publicado. */
    fun signOut(): Completable


    /**
     * Lee la entrada propia, publica `localRecord` solo si es mayor que el ya publicado (o si
     * aún no hay entrada) y devuelve los diez mejores, de mayor a menor. Fallos como
     * RemoteException.
     */
    fun loadRanking(localRecord: Int): Single<List<PlayerEntry>>

    /** Lee el bote: importe actual y último cobro. Fallos como RemoteException. */
    fun getPot(): Single<Pot>

    /**
     * Suma la aportación de una derrota al bote. Sin sesión no hace nada y no es un error.
     * Mejor esfuerzo: quien llame no debe esperar ni mostrar los fallos.
     */
    fun addToPot(): Completable
    /**
     * Cobra el bote: lectura previa y transacción en el servidor. Devuelve Claimed con las
     * monedas confirmadas por el servidor, o AlreadyClaimed si otro cobró antes. Fallos como
     * RemoteException; en ese caso no se ha cobrado nada.
     */
    fun claimPot(): Single<ClaimResult>
}