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
import com.androdevs.luckysevens.domain.PlayerEntry
import com.androdevs.luckysevens.domain.GameRepository
import com.androdevs.luckysevens.domain.PlayerState
import com.androdevs.luckysevens.domain.SpinResult
import com.androdevs.luckysevens.domain.LastClaim
import com.androdevs.luckysevens.domain.Pot
import com.androdevs.luckysevens.domain.ClaimResult


class RankingViewModelTest {

    private val repository = FakeOnlineRepository()
    private val localGame = LocalRecordGameRepository()

    private fun createViewModel() = RankingViewModel(repository, localGame, Schedulers.trampoline())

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

    @Test
    fun onScreenOpened_withoutSession_requestsNothing() {
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertTrue(repository.rankingRecords.isEmpty())
        assertNull(viewModel.uiState.topPlayers)
        assertFalse(viewModel.uiState.isLoadingRanking)
    }

    @Test
    fun onScreenOpened_withSession_sendsTheLocalRecordAndShowsTheList() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        localGame.record = 1450
        repository.ranking = listOf(
            PlayerEntry("uid-9", "Emanuel", 1450),
            PlayerEntry("uid-2", "Ana", 1200)
        )
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertEquals(listOf(1450), repository.rankingRecords)
        assertEquals(repository.ranking, viewModel.uiState.topPlayers)
        assertFalse(viewModel.uiState.isLoadingRanking)
        assertNull(viewModel.uiState.rankingError)
    }

    @Test
    fun onScreenOpened_emptyRanking_isAnEmptyListNotNull() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertEquals(emptyList<PlayerEntry>(), viewModel.uiState.topPlayers)
    }

    @Test
    fun onScreenOpened_whenItFails_keepsTheErrorType_andRetryRecovers() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.rankingError = RemoteException(RemoteError.NO_CONNECTION)
        val viewModel = createViewModel()

        viewModel.onScreenOpened()
        assertEquals(RemoteError.NO_CONNECTION, viewModel.uiState.rankingError)
        assertNull(viewModel.uiState.topPlayers)
        assertFalse(viewModel.uiState.isLoadingRanking)

        repository.rankingError = null
        viewModel.onRetryRanking()

        assertNull(viewModel.uiState.rankingError)
        assertEquals(emptyList<PlayerEntry>(), viewModel.uiState.topPlayers)
        assertEquals(2, repository.rankingRecords.size)
    }

    @Test
    fun onScreenOpened_unexpectedFailure_becomesOther() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.rankingError = IllegalStateException("raro")
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertEquals(RemoteError.OTHER, viewModel.uiState.rankingError)
    }

    @Test
    fun onScreenOpened_whileLoading_otherRequestsAreIgnored() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.rankingNeverEnds = true
        val viewModel = createViewModel()

        viewModel.onScreenOpened()
        assertTrue(viewModel.uiState.isLoadingRanking)
        viewModel.onRetryRanking()
        viewModel.onScreenOpened()

        assertEquals(1, repository.rankingRecords.size)
    }

    @Test
    fun signOut_clearsTheRankingData() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.ranking = listOf(PlayerEntry("uid-9", "Emanuel", 1000))
        val viewModel = createViewModel()
        viewModel.onScreenOpened()

        viewModel.onSignOutClicked()

        assertNull(viewModel.uiState.topPlayers)
        assertNull(viewModel.uiState.rankingError)
        assertFalse(viewModel.uiState.isLoadingRanking)
    }

    @Test
    fun signOut_whileLoading_cancelsTheLoad() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.rankingNeverEnds = true
        val viewModel = createViewModel()
        viewModel.onScreenOpened()

        viewModel.onSignOutClicked()

        assertFalse(viewModel.uiState.isLoadingRanking)
        assertEquals(SessionState.SignedOut, viewModel.uiState.session)
    }

    @Test
    fun onScreenOpened_withSession_alsoLoadsThePot() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.pot = Pot(140, LastClaim("uid-2", "Ana", 300))
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertEquals(repository.pot, viewModel.uiState.pot)
        assertFalse(viewModel.uiState.isLoadingPot)
        assertNull(viewModel.uiState.potError)
    }

    @Test
    fun onScreenOpened_withoutSession_doesNotAskForThePot() {
        val viewModel = createViewModel()

        viewModel.onScreenOpened()

        assertEquals(0, repository.potCalls)
        assertNull(viewModel.uiState.pot)
    }

    @Test
    fun potFailure_isIndependentOfTheRanking_andRetryRecovers() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.potError = RemoteException(RemoteError.NO_CONNECTION)
        val viewModel = createViewModel()

        viewModel.onScreenOpened()
        assertEquals(RemoteError.NO_CONNECTION, viewModel.uiState.potError)
        assertNull(viewModel.uiState.pot)
        assertNull(viewModel.uiState.rankingError)
        assertEquals(emptyList<PlayerEntry>(), viewModel.uiState.topPlayers)

        repository.potError = null
        viewModel.onRetryPot()

        assertNull(viewModel.uiState.potError)
        assertEquals(Pot(100, null), viewModel.uiState.pot)
    }

    @Test
    fun pot_whileLoading_otherRequestsAreIgnored() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        repository.potNeverEnds = true
        val viewModel = createViewModel()

        viewModel.onScreenOpened()
        assertTrue(viewModel.uiState.isLoadingPot)
        viewModel.onRetryPot()
        viewModel.onScreenOpened()

        assertEquals(1, repository.potCalls)
    }

    @Test
    fun signOut_clearsThePot() {
        repository.session = SessionState.SignedIn("uid-9", "Emanuel")
        val viewModel = createViewModel()
        viewModel.onScreenOpened()

        viewModel.onSignOutClicked()

        assertNull(viewModel.uiState.pot)
        assertNull(viewModel.uiState.potError)
        assertFalse(viewModel.uiState.isLoadingPot)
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
    var ranking: List<PlayerEntry> = emptyList()
    var rankingError: Throwable? = null
    var rankingNeverEnds = false
    val rankingRecords = mutableListOf<Int>()
    var pot: Pot = Pot(100, null)
    var potError: Throwable? = null
    var potNeverEnds = false
    var potCalls = 0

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

    override fun loadRanking(localRecord: Int): Single<List<PlayerEntry>> {
        rankingRecords.add(localRecord)
        val failure = rankingError
        return when {
            rankingNeverEnds -> Single.never()
            failure != null -> Single.error(failure)
            else -> Single.just(ranking)
        }
    }

    override fun getPot(): Single<Pot> {
        potCalls++
        val failure = potError
        return when {
            potNeverEnds -> Single.never()
            failure != null -> Single.error(failure)
            else -> Single.just(pot)
        }
    }
    override fun addToPot(): Completable = Completable.complete()

    override fun signOut(): Completable = Completable.fromAction {
        signOutCalls++
        session = SessionState.SignedOut
    }
    override fun claimPot(): Single<ClaimResult> = Single.just(ClaimResult.AlreadyClaimed)
}

/** GameRepository falso: solo devuelve el récord que la prueba le ordena. */
private class LocalRecordGameRepository(var record: Int = 1000) : GameRepository {
    override fun getPlayerState(): Single<PlayerState> = Single.fromCallable {
        PlayerState(balance = 1000, record = record, lastBonusDate = null)
    }

    override fun spin(bet: Int): Single<SpinResult> =
        Single.error(UnsupportedOperationException())

    override fun claimBonus(): Single<Boolean> =
        Single.error(UnsupportedOperationException())

    override fun saveWinLocation(
        historyId: Long,
        latitude: Double,
        longitude: Double
    ): Single<Boolean> = Single.error(UnsupportedOperationException())
    override fun creditPotCoins(amount: Int): Single<Boolean> = Single.just(true)
}