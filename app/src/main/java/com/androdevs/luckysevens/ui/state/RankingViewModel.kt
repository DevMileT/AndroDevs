package com.androdevs.luckysevens.ui.state

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:5
 *Year: 2026
 */

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.androdevs.luckysevens.LuckySevensApp
import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.RemoteException
import com.androdevs.luckysevens.domain.SessionState
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Scheduler
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.disposables.CompositeDisposable
import com.androdevs.luckysevens.domain.GameRepository
import io.reactivex.rxjava3.disposables.Disposable
import com.androdevs.luckysevens.domain.ClaimResult
import com.androdevs.luckysevens.domain.PotConstants


/**
 * Estado y acciones de lo online. Un solo ViewModel para toda la app: el Menú y
 * Ranking comparten la misma sesión. Gestiona la sesión y la carga del ranking.
 */
class RankingViewModel(
    private val onlineRepository: OnlineRepository,
    private val gameRepository: GameRepository,
    private val mainScheduler: Scheduler = AndroidSchedulers.mainThread()
) : ViewModel() {

    var uiState by mutableStateOf(RankingUiState())
        private set

    private val disposables = CompositeDisposable()

    // La carga del ranking en curso, para poder cancelarla al cerrar sesión.
    private var rankingCall: Disposable? = null
    private var potCall: Disposable? = null

    init {
        loadSession()
    }

    /** Espera la primera respuesta de Auth. Mientras tanto, session es null. */
    private fun loadSession() {
        disposables.add(
            onlineRepository.observeSessionOnce()
                .observeOn(mainScheduler)
                .subscribe(
                    { session -> uiState = uiState.copy(session = session) },
                    // Si no se puede leer, se trata como "sin sesión": el juego sigue y se puede
                    // intentar iniciar sesión. No hay nada que el jugador pueda corregir.
                    { uiState = uiState.copy(session = SessionState.SignedOut) }
                )
        )
    }

    /**
     * La ventana de cuentas de Google devolvió un token. Se cambia por una sesión de
     * Firebase y, al terminar, se vuelve a preguntar por el estado de la sesión.
     */
    fun onSignInTokenReceived(idToken: String) {
        if (uiState.isSigningIn) return
        uiState = uiState.copy(isSigningIn = true, error = null)
        disposables.add(
            onlineRepository.signInWithGoogleToken(idToken)
                // defer: la pregunta se prepara cuando el inicio de sesión ya ha terminado.
                .andThen(Single.defer { onlineRepository.observeSessionOnce() })
                .observeOn(mainScheduler)
                .subscribe(
                    { session -> uiState = uiState.copy(session = session, isSigningIn = false) },
                    { error -> uiState = uiState.copy(isSigningIn = false, error = errorOf(error)) }
                )
        )
    }

    /** La ventana de cuentas falló (sin Google Play Services, sin cuenta...). Cancelar NO es un fallo. */
    fun onSignInFailed(error: RemoteError = RemoteError.OTHER) {
        uiState = uiState.copy(error = error)
    }

    /** Cerrar sesión: sin confirmación y sin tocar los datos locales. No hace nada si se está cobrando. */
    fun onSignOutClicked() {
        if (uiState.isClaiming) return
        disposables.add(
            onlineRepository.signOut()
                .andThen(Single.defer { onlineRepository.observeSessionOnce() })
                .observeOn(mainScheduler)
                .subscribe(
                    { session ->
                        // Si había cargas en vuelo, se cancelan: sus respuestas ya no importan.
                        rankingCall?.dispose()
                        potCall?.dispose()
                        uiState = uiState.copy(
                            session = session,
                            topPlayers = null,
                            rankingError = null,
                            isLoadingRanking = false,
                            pot = null,
                            potError = null,
                            isLoadingPot = false
                        )
                    },
                    { uiState = uiState.copy(error = RemoteError.OTHER) }
                )
        )
    }

    /** La pantalla Ranking se ha abierto con sesión (o la sesión ha cambiado estando abierta). */
    fun onScreenOpened() {
        loadRanking()
        loadPot()
    }

    /** El jugador pulsó «Reintentar» en la tarjeta del bote. */
    fun onRetryPot() {
        loadPot()
    }

    /** El jugador pulsó «Reintentar» en la tarjeta del ranking. */
    fun onRetryRanking() {
        loadRanking()
    }
    /**
     * Cobrar el bote. Primero el servidor confirma el cobro y solo después se abonan las
     * monedas en SQLite. isClaiming se activa antes de lanzar nada: una segunda pulsación
     * rápida no hace nada (CA-65).
     */
    fun onClaimPotClicked() {
        val state = uiState
        if (state.session !is SessionState.SignedIn) return
        if (state.isClaiming) return
        val pot = state.pot ?: return
        if (pot.amount < PotConstants.MIN_CLAIM) return
        uiState = state.copy(isClaiming = true, claimResult = null)
        disposables.add(
            onlineRepository.claimPot()
                .flatMap { result ->
                    when (result) {
                        // Confirmado por el servidor: ahora se abonan las monedas (un solo UPDATE).
                        is ClaimResult.Claimed ->
                            gameRepository.creditPotCoins(result.amount)
                                .map<ClaimResult> { updated ->
                                    check(updated) { "No se pudo abonar el bote" }
                                    result
                                }
                        ClaimResult.AlreadyClaimed -> Single.just<ClaimResult>(result)
                    }
                }
                .observeOn(mainScheduler)
                .subscribe(
                    { result ->
                        uiState = uiState.copy(isClaiming = false, claimResult = result)
                        // El bote ha cambiado y el récord puede haber subido: se vuelven a leer.
                        loadPot()
                        loadRanking()
                    },
                    // Si algo falla no se acredita nada y el botón vuelve a quedar activo (CA-68).
                    { error -> uiState = uiState.copy(isClaiming = false, error = errorOf(error)) }
                )
        )
    }

    /** La pantalla ya mostró el resultado del cobro. */
    fun onClaimResultShown() {
        uiState = uiState.copy(claimResult = null)
    }

    /**
     * Lee el récord local y pide el ranking (el repositorio publica el récord si procede y
     * devuelve el top 10). Sin sesión no hace nada; con una carga en curso, tampoco.
     * flatMap encadena las dos operaciones: la segunda empieza cuando termina la primera.
     */
    private fun loadRanking() {
        if (uiState.session !is SessionState.SignedIn) return
        if (uiState.isLoadingRanking) return
        uiState = uiState.copy(isLoadingRanking = true, rankingError = null)
        val call = gameRepository.getPlayerState()
            .flatMap { state -> onlineRepository.loadRanking(state.record) }
            .observeOn(mainScheduler)
            .subscribe(
                { players ->
                    uiState = uiState.copy(topPlayers = players, isLoadingRanking = false)
                },
                { error ->
                    uiState = uiState.copy(isLoadingRanking = false, rankingError = errorOf(error))
                }
            )
        rankingCall = call
        disposables.add(call)
    }

    /** Lee el bote. Mismas reglas que el ranking: sin sesión o con una lectura en curso, nada. */
    private fun loadPot() {
        if (uiState.session !is SessionState.SignedIn) return
        if (uiState.isLoadingPot) return
        uiState = uiState.copy(isLoadingPot = true, potError = null)
        val call = onlineRepository.getPot()
            .observeOn(mainScheduler)
            .subscribe(
                { pot -> uiState = uiState.copy(pot = pot, isLoadingPot = false) },
                { error -> uiState = uiState.copy(isLoadingPot = false, potError = errorOf(error)) }
            )
        potCall = call
        disposables.add(call)
    }

    /** La pantalla ya mostró el error. */
    fun onErrorShown() {
        uiState = uiState.copy(error = null)
    }

    override fun onCleared() {
        disposables.clear()
    }

    private fun errorOf(error: Throwable): RemoteError =
        (error as? RemoteException)?.error ?: RemoteError.OTHER
}

/** Crea el RankingViewModel con las dependencias de la Application sin Hilt. */
class RankingViewModelFactory(private val app: LuckySevensApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        require(modelClass.isAssignableFrom(RankingViewModel::class.java)) {
            "ViewModel desconocido: $modelClass"
        }
        return RankingViewModel(app.onlineRepository, app.gameRepository) as T
    }
}