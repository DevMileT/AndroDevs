package com.androdevs.luckysevens.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.ui.theme.ButtonAmber
import com.androdevs.luckysevens.ui.theme.MenuHistoryBorder
import com.androdevs.luckysevens.ui.theme.MenuHistoryFill
import com.androdevs.luckysevens.ui.theme.MenuPlayBorder
import com.androdevs.luckysevens.ui.theme.MenuPlayFill
import com.androdevs.luckysevens.ui.theme.MenuSettingsBorder
import com.androdevs.luckysevens.ui.theme.MenuSettingsFill
import com.androdevs.luckysevens.ui.theme.MenuStatsBorder
import com.androdevs.luckysevens.ui.theme.MenuStatsFill
import com.androdevs.luckysevens.ui.theme.TextLight
import com.androdevs.luckysevens.ui.util.formatNumber
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import com.androdevs.luckysevens.domain.SessionState
import com.androdevs.luckysevens.ui.theme.MenuRankingBorder
import com.androdevs.luckysevens.ui.theme.MenuRankingFill

// Separación vertical entre los botones del Menú (16 dp: con seis elementos hay que ahorrar altura).
private val MenuButtonSpacing = 16.dp

@Composable
fun MenuScreen(
    balance: Int,
    canClaimBonus: Boolean,
    onPlayClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onStatsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onRankingClick: () -> Unit,
    onClaimBonusClick: () -> Unit,
    session: SessionState?,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {

    Column(

        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.logo_lucky_sevens),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp)
                    .width(136.dp),
                contentScale = ContentScale.FillWidth
            )
            NavigationDropdown(
                onPlayClick = onPlayClick,
                onHistoryClick = onHistoryClick,
                onStatsClick = onStatsClick,
                onSettingsClick = onSettingsClick,
                onRankingClick = onRankingClick,
                session = session,
                onSignInClick = onSignInClick,
                onSignOutClick = onSignOutClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(25.dp))
        BalancePill(balance = balance)
        Spacer(modifier = Modifier.height(26.dp))
        MenuButton(
            text = stringResource(R.string.menu_play),
            iconRes = R.drawable.ic_gamepad,
            fillColor = MenuPlayFill,
            borderColor = MenuPlayBorder,
            onClick = onPlayClick
        )
        Spacer(modifier = Modifier.height(MenuButtonSpacing))
        MenuButton(
            text = stringResource(R.string.menu_history),
            iconRes = R.drawable.ic_list,
            fillColor = MenuHistoryFill,
            borderColor = MenuHistoryBorder,
            onClick = onHistoryClick
        )
        Spacer(modifier = Modifier.height(MenuButtonSpacing))
        MenuButton(
            text = stringResource(R.string.menu_stats),
            iconRes = R.drawable.ic_stats,
            fillColor = MenuStatsFill,
            borderColor = MenuStatsBorder,
            onClick = onStatsClick,
            iconTint = Color.Unspecified
        )
        Spacer(modifier = Modifier.height(MenuButtonSpacing))
        MenuButton(
            text = stringResource(R.string.menu_settings),
            iconRes = R.drawable.ic_settings,
            fillColor = MenuSettingsFill,
            borderColor = MenuSettingsBorder,
            onClick = onSettingsClick
        )
        Spacer(modifier = Modifier.height(MenuButtonSpacing))
        MenuButton(
            text = stringResource(R.string.menu_ranking),
            iconRes = R.drawable.ic_trophy,
            fillColor = MenuRankingFill,
            borderColor = MenuRankingBorder,
            onClick = onRankingClick,
            iconTint = Color.Unspecified
        )
        Spacer(modifier = Modifier.height(MenuButtonSpacing))
        BonusButton(canClaim = canClaimBonus, onClick = onClaimBonusClick)
    }
}

// Píldora con la moneda, el saldo y la etiqueta Saldo actual.
@Composable
private fun BalancePill(balance: Int) {
    Column(
        modifier = Modifier
            .width(219.dp)
            .border(width = 2.dp, color = ButtonAmber, shape = RoundedCornerShape(percent = 50))
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.offset(x = (-14).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ic_coin),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatNumber(balance),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ButtonAmber
            )
        }
        Text(
            text = stringResource(R.string.menu_balance_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

// Botón de sección: icono a la izquierda y texto alineado, con relleno y borde de color.
@Composable
private fun MenuButton(
    text: String,
    iconRes: Int,
    fillColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    iconTint: Color = TextLight
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(0.73f).height(60.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = fillColor,
            contentColor = TextLight
        ),
        border = BorderStroke(2.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
// Icono de tres rayas con su desplegable de navegación.
// Ofrece las mismas cinco opciones que los botones (el bonus no entra porque no es navegación)
// y, según la sesión, "Iniciar sesión" o "Cerrar sesión". Con session = null (cargando) no ofrece ninguna.
@Composable
private fun NavigationDropdown(
    onPlayClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onStatsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onRankingClick: () -> Unit,
    session: SessionState?,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_menu),
                contentDescription = stringResource(R.string.menu_open_description),
                modifier = Modifier.size(40.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_play)) },
                onClick = {
                    expanded = false
                    onPlayClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_history)) },
                onClick = {
                    expanded = false
                    onHistoryClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_stats)) },
                onClick = {
                    expanded = false
                    onStatsClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_settings)) },
                onClick = {
                    expanded = false
                    onSettingsClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_ranking)) },
                onClick = {
                    expanded = false
                    onRankingClick()
                }
            )
            when (session) {
                null -> Unit // todavía se está leyendo la sesión: no se ofrece nada
                SessionState.SignedOut -> DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_sign_in)) },
                    onClick = {
                        expanded = false
                        onSignInClick()
                    }
                )
                is SessionState.SignedIn -> DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_sign_out)) },
                    onClick = {
                        expanded = false
                        onSignOutClick()
                    }
                )
            }
        }
    }
}
// Botón del bonus diario: dorado y distinto de los de navegación.
// Si ya se reclamó hoy queda atenuado y desactivado.
@Composable
private fun BonusButton(
    canClaim: Boolean,
    onClick: () -> Unit
) {
    val fill = MaterialTheme.colorScheme.primary
    val content = MaterialTheme.colorScheme.onPrimary
    Button(
        onClick = onClick,
        enabled = canClaim,
        modifier = Modifier.fillMaxWidth(0.73f).height(60.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = content,
            disabledContainerColor = fill.copy(alpha = 0.3f),
            disabledContentColor = TextLight.copy(alpha = 0.7f)
        ),
        border = BorderStroke(
            2.dp,
            if (canClaim) ButtonAmber else ButtonAmber.copy(alpha = 0.3f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Text(
            text = stringResource(
                if (canClaim) R.string.menu_bonus_available else R.string.menu_bonus_claimed
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

    }
}