package com.androdevs.luckysevens.ui.screens

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 15:0
 *Year: 2026
 */
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.domain.PlayerEntry
import com.androdevs.luckysevens.domain.SessionState
import com.androdevs.luckysevens.ui.components.TitleTopBar
import com.androdevs.luckysevens.ui.navigation.onlineErrorTextRes
import com.androdevs.luckysevens.ui.state.RankingUiState
import com.androdevs.luckysevens.ui.theme.ButtonAmber
import com.androdevs.luckysevens.ui.theme.ButtonAmberText
import com.androdevs.luckysevens.ui.theme.HistoryCardBorder
import com.androdevs.luckysevens.ui.theme.HistoryCardFill
import com.androdevs.luckysevens.ui.theme.TextLight
import com.androdevs.luckysevens.ui.util.formatNumber
import com.androdevs.luckysevens.domain.PotConstants
import androidx.activity.compose.BackHandler
@Composable
fun RankingScreen(
    uiState: RankingUiState,
    onBackClick: () -> Unit,
    onScreenOpened: () -> Unit,
    onRetryClick: () -> Unit,
    onClaimClick: () -> Unit,
    onRetryPotClick: () -> Unit,
    onSignInClick: () -> Unit,
) {
    val session = uiState.session
    // Mientras se cobra, el Atrás del sistema no hace nada (como durante un giro).
    BackHandler(enabled = uiState.isClaiming) { }
    // Carga al entrar y cada vez que cambia la sesión (por ejemplo, tras iniciar sesión aquí mismo).
    LaunchedEffect(session) {
        if (session is SessionState.SignedIn) onScreenOpened()
    }
    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        TitleTopBar(
            title = stringResource(R.string.menu_ranking),
            onBackClick = onBackClick,
            backEnabled = !uiState.isClaiming
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (session) {
                // Todavía se está leyendo la sesión: no se decide nada.
                null -> InfoCard { LoadingRow() }
                SessionState.SignedOut -> InfoCard {
                    Text(
                        text = stringResource(R.string.ranking_sign_in_prompt),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextLight,
                        textAlign = TextAlign.Center
                    )
                    AmberButton(
                        text = stringResource(R.string.ranking_sign_in_button),
                        enabled = !uiState.isSigningIn,
                        onClick = onSignInClick
                    )
                }
                is SessionState.SignedIn -> {
                    Text(
                        text = stringResource(R.string.online_welcome, session.name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextLight
                    )
                    PotCard(uiState = uiState, onClaimClick = onClaimClick, onRetryClick = onRetryPotClick)
                    TopPlayersCard(uiState = uiState, myUid = session.uid, onRetryClick = onRetryClick)
                }
            }
        }
    }
}

// Tarjeta del top 10: cargando, error con «Reintentar», vacío o la lista.
@Composable
private fun TopPlayersCard(uiState: RankingUiState, myUid: String, onRetryClick: () -> Unit) {
    val players = uiState.topPlayers
    val rankingError = uiState.rankingError
    InfoCard {
        Text(
            text = stringResource(R.string.ranking_top_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ButtonAmber
        )
        when {
            uiState.isLoadingRanking -> LoadingRow()
            rankingError != null -> {
                Text(
                    text = stringResource(onlineErrorTextRes(rankingError)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextLight,
                    textAlign = TextAlign.Center
                )
                AmberButton(text = stringResource(R.string.ranking_retry), onClick = onRetryClick)
            }
            // Aún no se ha pedido nada (el primer fotograma antes de que arranque la carga).
            players == null -> LoadingRow()
            players.isEmpty() -> Text(
                text = stringResource(R.string.ranking_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = TextLight,
                textAlign = TextAlign.Center
            )
            else -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                players.forEachIndexed { index, player ->
                    PlayerRow(position = index + 1, player = player, isMe = player.uid == myUid)
                }
            }
        }
    }
}
// Tarjeta del bote: importe, cuánto falta para cobrarlo y último cobro. El botón de cobrar llega en el 6B.
@Composable
private fun PotCard(uiState: RankingUiState, onClaimClick: () -> Unit, onRetryClick: () -> Unit) {
    val pot = uiState.pot
    val potError = uiState.potError
    InfoCard {
        Text(
            text = stringResource(R.string.pot_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ButtonAmber
        )
        when {
            uiState.isLoadingPot -> LoadingRow()
            potError != null -> {
                Text(
                    text = stringResource(onlineErrorTextRes(potError)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextLight,
                    textAlign = TextAlign.Center
                )
                AmberButton(text = stringResource(R.string.ranking_retry), onClick = onRetryClick)
            }
            pot == null -> LoadingRow()
            else -> {
                Text(
                    text = stringResource(R.string.pot_amount, formatNumber(pot.amount)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextLight
                )
                if (pot.amount >= PotConstants.MIN_CLAIM) {
                    AmberButton(
                        text = stringResource(
                            if (uiState.isClaiming) R.string.pot_claiming else R.string.pot_claim_button
                        ),
                        enabled = !uiState.isClaiming,
                        onClick = onClaimClick
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.pot_missing,
                            formatNumber(PotConstants.MIN_CLAIM - pot.amount)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLight,
                        textAlign = TextAlign.Center
                    )
                }
                val last = pot.lastClaim
                Text(
                    text = if (last != null) {
                        stringResource(R.string.pot_last_claim, last.name, formatNumber(last.amount))
                    } else {
                        stringResource(R.string.pot_no_claim)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLight,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// Fila del top 10: posición, nombre de pila y récord. La propia va resaltada en ámbar.
@Composable
private fun PlayerRow(position: Int, player: PlayerEntry, isMe: Boolean) {
    val shape = RoundedCornerShape(10.dp)
    val name = if (isMe) "${player.name} (${stringResource(R.string.ranking_you)})" else player.name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMe) {
                    Modifier
                        .background(ButtonAmber.copy(alpha = 0.25f), shape)
                        .border(2.dp, ButtonAmber, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = position.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextLight,
            modifier = Modifier.width(32.dp)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = TextLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatNumber(player.record),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ButtonAmber
        )
    }
}

// Tarjeta con el mismo estilo que las de Estadísticas e Historial.
@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HistoryCardFill, RoundedCornerShape(16.dp))
            .border(2.dp, HistoryCardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun LoadingRow() {
    CircularProgressIndicator(color = ButtonAmber, modifier = Modifier.size(32.dp))
    Text(
        text = stringResource(R.string.ranking_loading),
        style = MaterialTheme.typography.bodyLarge,
        color = TextLight
    )
}

// Botón ámbar con texto marrón, como el de la Bienvenida.
@Composable
private fun AmberButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ButtonAmber,
            contentColor = ButtonAmberText,
            disabledContainerColor = ButtonAmber.copy(alpha = 0.3f),
            disabledContentColor = ButtonAmberText.copy(alpha = 0.6f)
        )
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}