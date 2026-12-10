package com.androdevs.luckysevens.ui.state

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:0
 *Year: 2026
 */
import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.RemoteException
import com.androdevs.luckysevens.domain.SessionState
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de PC de la parte de sesión del RankingViewModel, con un repositorio falso. */
class RankingViewModelTest {

    private val repository = FakeOnlineRepository()

    // trampoline: el trabajo corre al momento y en el mismo hilo, así las pruebas son síncronas.
    private fun createViewModel() = RankingViewModel(repository, Schedulers.trampoline())

    @Test
    fun init_withoutSession_showsSignedOut() {
        val viewModel = createViewModel()

        assertEquals(SessionState.SignedOut, viewModel.uiState.session)
    }

    @Test
    fun init_withSession_showsSignedIn() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")

        val viewModel = createViewModel()

        assertEquals(SessionState.SignedIn("uid-9", "Emanuel"), viewModel.uiState.session)
    }

    @Test
    fun init_whenReadFails_fallsBackToSignedOut() {
        repository.sessionError = IllegalStateException("fallo")

        val viewModel = createViewModel()

        assertEquals(SessionState.SignedOut, viewModel.uiState.session)
        assertNull(viewModel.uiState.error)
    }

    @Test
    fun signIn_success_updatesSessionAndPassesTheToken() {
        val viewModel = createViewModel()

        viewModel.onSignInTokenReceived("token-abc")

        assertEquals(listOf("token-abc"), repository.signInTokens)
        assertEquals(SessionState.SignedIn("uid-1", "Milena"), viewModel.uiState.session)
        assertFalse(viewModel.uiState.isSigningIn)
        assertNull(viewModel.uiState.error)
    }

    @Test
    fun signIn_remoteFailure_keepsTheErrorType() {
        repository.signInError = RemoteException(RemoteError.NO_CONNECTION)
        val viewModel = createViewModel()

        viewModel.onSignInTokenReceived("token-abc")

        assertEquals(RemoteError.NO_CONNECTION, viewModel.uiState.error)
        assertEquals(SessionState.SignedOut, viewModel.uiState.session)
        assertFalse(viewModel.uiState.isSigningIn)
    }

    @Test
    fun signIn_unexpectedFailure_becomesOther() {
        repository.signInError = IllegalStateException("raro")
        val viewModel = createViewModel()

        viewModel.onSignInTokenReceived("token-abc")

        assertEquals(RemoteError.OTHER, viewModel.uiState.error)
    }

    @Test
    fun signIn_whileInProgress_secondTokenIsIgnored() {
        repository.signInNeverEnds = true
        val viewModel = createViewModel()

        viewModel.onSignInTokenReceived("a")
        assertTrue(viewModel.uiState.isSigningIn)
        viewModel.onSignInTokenReceived("b")

        assertEquals(listOf("a"), repository.signInTokens)
    }

    @Test
    fun signOut_leavesSignedOut() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        val viewModel = createViewModel()

        viewModel.onSignOutClicked()

        assertEquals(1, repository.signOutCalls)
        assertEquals(SessionState.SignedOut, viewModel.uiState.session)
    }

    @Test
    fun onSignInFailed_setsTheError_andOnErrorShownClearsIt() {
        val viewModel = createViewModel()

        viewModel.onSignInFailed()
        assertEquals(RemoteError.OTHER, viewModel.uiState.error)

        viewModel.onErrorShown()
        assertNull(viewModel.uiState.error)
    }
}

/** Repositorio falso: devuelve lo que la prueba le ordena, sin tocar Firebase. */
private class FakeOnlineRepository : OnlineRepository {
    var session: SessionState = SessionState.SignedOut
    var sessionError: Throwable? = null
    var signInError: Throwable? = null
    var signInNeverEnds = false
    val signInTokens = mutableListOf<String>()
    var signOutCalls = 0

    // fromCallable: se evalúa al suscribirse, no al crear el Single (importa tras iniciar sesión).
    override fun observeSessionOnce(): Single<SessionState> = Single.fromCallable {
        sessionError?.let { throw it }
        session
    }

    override fun signInWithGoogleToken(idToken: String): Completable {
        signInTokens.add(idToken)
        val failure = signInError
        return when {
            signInNeverEnds -> Completable.never()
            failure != null -> Completable.error(failure)
            else -> Completable.fromAction { session = SessionState.SignedIn("uid-1", "Milena") }
        }
    }

    override fun signOut(): Completable = Completable.fromAction {
        signOutCalls++
        session = SessionState.SignedOut
    }
}