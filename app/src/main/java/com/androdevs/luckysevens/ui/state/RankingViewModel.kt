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

/**
 * Estado y acciones de lo online. Un solo ViewModel para toda la app (D-49): el Menú y
 * Ranking comparten la misma sesión. Por ahora solo gestiona la sesión (Fase 4).
 */
class RankingViewModel(
    private val onlineRepository: OnlineRepository,
    private val mainScheduler: Scheduler = AndroidSchedulers.mainThread()
) : ViewModel() {

    var uiState by mutableStateOf(RankingUiState())
        private set

    private val disposables = CompositeDisposable()

    init {
        loadSession()
    }

    /** Espera la primera respuesta de Auth (D-37). Mientras tanto, session es null. */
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
     * La ventana de cuentas de Google devolvió un token (D-42). Se cambia por una sesión de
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

    /** Cerrar sesión: sin confirmación y sin tocar los datos locales (D-44). */
    fun onSignOutClicked() {
        disposables.add(
            onlineRepository.signOut()
                .andThen(Single.defer { onlineRepository.observeSessionOnce() })
                .observeOn(mainScheduler)
                .subscribe(
                    { session -> uiState = uiState.copy(session = session) },
                    { uiState = uiState.copy(error = RemoteError.OTHER) }
                )
        )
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
        return RankingViewModel(app.onlineRepository) as T
    }
}