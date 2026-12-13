package com.androdevs.luckysevens.ui.navigation

/**
 *Project: LuckySevens
 *Created by: Milena
 *On: 28/10/2026 at 11:0
 *Year: 2026
 */

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.ui.screens.GameScreen
import com.androdevs.luckysevens.ui.screens.HistoryScreen
import com.androdevs.luckysevens.ui.screens.MenuScreen
import com.androdevs.luckysevens.ui.screens.SettingsScreen
import com.androdevs.luckysevens.ui.screens.StatsScreen
import com.androdevs.luckysevens.ui.screens.WelcomeScreen
import com.androdevs.luckysevens.ui.state.GameError
import com.androdevs.luckysevens.ui.state.GameViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.androdevs.luckysevens.LuckySevensApp
import com.androdevs.luckysevens.ui.state.HistoryViewModel
import com.androdevs.luckysevens.ui.state.ScreenViewModelFactory
import com.androdevs.luckysevens.ui.state.StatsViewModel
import com.androdevs.luckysevens.ui.screens.HelpScreen
import com.androdevs.luckysevens.audio.AudioConnection
import com.androdevs.luckysevens.ui.state.SettingsViewModel
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.androdevs.luckysevens.ui.state.RankingViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.SessionState
import com.androdevs.luckysevens.ui.components.PrivacyNoticeDialog
import com.androdevs.luckysevens.ui.util.GoogleSignInHelper
import com.androdevs.luckysevens.ui.util.GoogleSignInResult
import kotlinx.coroutines.launch
import com.androdevs.luckysevens.ui.screens.RankingScreen
import com.androdevs.luckysevens.domain.ClaimResult
import com.androdevs.luckysevens.ui.util.formatNumber
@Composable
fun MainNavigation(
    viewModel: GameViewModel,
    rankingViewModel: RankingViewModel,
    audioConnection: AudioConnection
) {
    val navController = rememberNavController()
    // El saldo y el bonus vienen del GameViewModel (SQLite) y se pasan a las pantallas que los
    // muestran: Menú y Juego. Si el estado cambia, estas pantallas se repintan.
    val uiState = viewModel.uiState
    val rankingState = rankingViewModel.uiState
    // Aviso breve si algo falla al leer o guardar (sin mockup: diseño provisional).
    val context = LocalContext.current
    // El texto se resuelve aquí, en la composición, con stringResource: así sigue al idioma del móvil.
    val errorText = uiState.error?.let { stringResource(errorTextRes(it)) }
    LaunchedEffect(uiState.error) {
        if (errorText != null) {
            Toast.makeText(context, errorText, Toast.LENGTH_LONG).show()
            viewModel.onErrorShown()
        }
    }

    // Factory de los ViewModels de Historial y Estadísticas. Cada uno se crea al entrar en su
    // pantalla y se descarta al salir, así cada visita vuelve a consultar SQLite.
    val screenViewModelFactory = remember {
        ScreenViewModelFactory(context.applicationContext as LuckySevensApp)
    }

    val appPreferences = remember {
        (context.applicationContext as LuckySevensApp).appPreferences
    }
    // Vuelve al Menú sin sacarlo nunca de la pila (evita problemas con pulsaciones dobles).
    val goBackToMenu: () -> Unit = {
        navController.popBackStack(Routes.MENU, inclusive = false)
    }
    // --- Inicio de sesión con Google ---
    val coroutineScope = rememberCoroutineScope()
    // rememberSaveable: el aviso sigue en pantalla si Android recrea la Activity.
    var showPrivacyNotice by rememberSaveable { mutableStateOf(false) }
    // Evita abrir la ventana de Google dos veces si se pulsa de nuevo mientras está abierta.
    var isGoogleWindowOpen by remember { mutableStateOf(false) }

    val startGoogleSignIn: () -> Unit = {
        if (!isGoogleWindowOpen) {
            isGoogleWindowOpen = true
            coroutineScope.launch {
                try {
                    when (val result = GoogleSignInHelper.requestToken(context)) {
                        is GoogleSignInResult.Token ->
                            rankingViewModel.onSignInTokenReceived(result.idToken)
                        GoogleSignInResult.Cancelled -> Unit // cerrar la ventana no es un error
                        is GoogleSignInResult.Failed ->
                            rankingViewModel.onSignInFailed(result.error)
                    }
                } finally {
                    isGoogleWindowOpen = false
                }
            }
        }
    }
    val onSignInClick: () -> Unit = {
        if (appPreferences.onlinePrivacySeen) startGoogleSignIn() else showPrivacyNotice = true
    }
    if (showPrivacyNotice) {
        PrivacyNoticeDialog(
            onContinue = {
                appPreferences.onlinePrivacySeen = true
                showPrivacyNotice = false
                startGoogleSignIn()
            },
            onCancel = { showPrivacyNotice = false }
        )
    }

    // Aviso breve si falla el inicio de sesión (mismo patrón que los errores del juego).
    val onlineErrorText = rankingState.error?.let { stringResource(onlineErrorTextRes(it)) }
    LaunchedEffect(rankingState.error) {
        if (onlineErrorText != null) {
            Toast.makeText(context, onlineErrorText, Toast.LENGTH_LONG).show()
            rankingViewModel.onErrorShown()
        }
    }
    // Resultado del cobro del bote: aviso breve y, si se cobró, el saldo visible se vuelve a leer.
    val claimResult = rankingState.claimResult
    val claimText = when (claimResult) {
        is ClaimResult.Claimed ->
            stringResource(R.string.pot_claimed, formatNumber(claimResult.amount))
        ClaimResult.AlreadyClaimed -> stringResource(R.string.pot_already_claimed)
        null -> null
    }
    LaunchedEffect(claimResult) {
        if (claimText != null) {
            Toast.makeText(context, claimText, Toast.LENGTH_LONG).show()
            if (claimResult is ClaimResult.Claimed) viewModel.refreshState()
            rankingViewModel.onClaimResultShown()
        }
    }

    // Saludo solo cuando se acaba de iniciar sesión (de "sin sesión" a "con sesión"),
    // no cada vez que se abre la app con la sesión ya guardada.
    // El texto se resuelve en la composición, con stringResource, igual que errorText.
    var previousSession by remember { mutableStateOf<SessionState?>(null) }
    val welcomeText = (rankingState.session as? SessionState.SignedIn)
        ?.let { stringResource(R.string.online_welcome, it.name) }
    LaunchedEffect(rankingState.session) {
        val session = rankingState.session
        if (previousSession == SessionState.SignedOut &&
            session is SessionState.SignedIn &&
            welcomeText != null
        ) {
            Toast.makeText(context, welcomeText, Toast.LENGTH_SHORT).show()
        }
        previousSession = session
    }
    NavHost(navController = navController, startDestination = Routes.WELCOME) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onStartClick = {
                    navController.navigate(Routes.MENU) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.MENU) {
            MenuScreen(
                balance = uiState.balance,
                canClaimBonus = uiState.canClaimBonus,
                onPlayClick = { navController.navigate(Routes.GAME) },
                onHistoryClick = { navController.navigate(Routes.HISTORY) },
                onStatsClick = { navController.navigate(Routes.STATS) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                onRankingClick = { navController.navigate(Routes.RANKING) },
                onClaimBonusClick = viewModel::onClaimBonusClicked,
                session = rankingState.session,
                onSignInClick = onSignInClick,
                onSignOutClick = rankingViewModel::onSignOutClicked
            )
        }
        composable(Routes.GAME) {
            GameScreen(
                uiState = uiState,
                onBackClick = goBackToMenu,
                onDecreaseBet = viewModel::onDecreaseBet,
                onIncreaseBet = viewModel::onIncreaseBet,
                onSpinClick = viewModel::onSpinClicked,
                onSpinAnimationFinished = viewModel::onSpinAnimationFinished,
                onPlaySpinSound = audioConnection::playSpin,
                onPlayResultSound = audioConnection::playResult,
                onEffectsLaunched = viewModel::onEffectsLaunched,
                onWinLocationFound = viewModel::onWinLocationFound,
                wasPermissionAsked = { appPreferences.permissionsAsked },
                onPermissionAsked = { appPreferences.permissionsAsked = true },
                onResultDismissed = viewModel::onResultDismissed
            )
        }
        composable(Routes.HISTORY) {
            val historyViewModel: HistoryViewModel = viewModel(factory = screenViewModelFactory)
            HistoryScreen(
                uiState = historyViewModel.uiState,
                onFilterSelected = historyViewModel::onFilterSelected,
                onBackClick = goBackToMenu
            )
        }
        composable(Routes.STATS) {
            val statsViewModel: StatsViewModel = viewModel(factory = screenViewModelFactory)
            StatsScreen(uiState = statsViewModel.uiState, onBackClick = goBackToMenu)
        }
        composable(Routes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(factory = screenViewModelFactory)
            // Selector de archivos del sistema: no pide permisos. Devuelve la URI elegida o null.
            val pickMusicLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    // Para que el acceso siga valiendo después de reiniciar el móvil.
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (e: SecurityException) {
                        // No se pudo conservar: valdrá hasta que se reinicie el móvil.
                    }
                    settingsViewModel.onDeviceMusicPicked(uri.toString(), displayNameOf(context, uri))
                    audioConnection.refreshSettings()
                }
            }
            SettingsScreen(
                uiState = settingsViewModel.uiState,
                onMusicChange = { enabled ->
                    // Primero se guarda el ajuste y después se avisa al servicio (opción A).
                    settingsViewModel.onMusicChange(enabled)
                    audioConnection.refreshSettings()
                },
                onEffectsChange = settingsViewModel::onEffectsChange,
                onOfficialMelodyClick = {
                    settingsViewModel.onOfficialMelodySelected()
                    audioConnection.refreshSettings()
                },
                onDeviceMelodyClick = {
                    settingsViewModel.onDeviceMelodySelected()
                    audioConnection.refreshSettings()
                },
                onPickMusicClick = { pickMusicLauncher.launch(arrayOf("audio/*")) },
                onBackClick = goBackToMenu,
                onHelpClick = { navController.navigate(Routes.HELP) }
            )
        }
        composable(Routes.HELP) {
            // Vuelve solo un paso (a Ajustes), a diferencia de goBackToMenu, que saltaría al Menú.
            HelpScreen(onBackClick = { navController.popBackStack() })
        }
        composable(Routes.RANKING) {
            RankingScreen(
                uiState = rankingState,
                onBackClick = goBackToMenu,
                onScreenOpened = rankingViewModel::onScreenOpened,
                onRetryClick = rankingViewModel::onRetryRanking,
                onClaimClick = rankingViewModel::onClaimPotClicked,
                onRetryPotClick = rankingViewModel::onRetryPot,
                onSignInClick = onSignInClick
            )
        }
    }
}

private fun errorTextRes(error: GameError): Int = when (error) {
    GameError.LOAD_FAILED -> R.string.error_load_failed
    GameError.SPIN_FAILED -> R.string.error_spin_failed
    GameError.BONUS_FAILED -> R.string.error_bonus_failed
}
// Texto de cada tipo de fallo online (el aviso breve del inicio de sesión y la tarjeta del ranking).
internal fun onlineErrorTextRes(error: RemoteError): Int = when (error) {
    RemoteError.NO_CONNECTION -> R.string.online_error_no_connection
    RemoteError.NO_SESSION -> R.string.online_error_no_session
    RemoteError.REJECTED -> R.string.online_error_rejected
    RemoteError.OTHER -> R.string.online_error_other
}

// Nombre del archivo que ha elegido el jugador, para enseñarlo en Ajustes.
private fun displayNameOf(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column >= 0 && cursor.moveToFirst()) {
                cursor.getString(column)?.let { return it }
            }
        }
    return uri.lastPathSegment ?: ""
}