package com.androdevs.luckysevens.ui.state

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:5
 *Year: 2026
 */

import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.SessionState
import com.androdevs.luckysevens.domain.PlayerEntry
import com.androdevs.luckysevens.domain.Pot
import com.androdevs.luckysevens.domain.ClaimResult
/**
 * Estado de lo online: sesión y ranking (el bote se añadirá en la Fase 6).
 *
 * session es null mientras se espera la primera respuesta de Firebase Auth: la
 * pantalla debe mostrar "Cargando" y no decidir todavía si ofrece iniciar sesión.
 */
data class RankingUiState(
    val session: SessionState? = null,
    /** Hay un inicio de sesión en curso (cambio del token por la sesión). Evita dobles pulsaciones. */
    val isSigningIn: Boolean = false,
    /** Último fallo del inicio de sesión pendiente de mostrar (aviso breve), o null. */
    val error: RemoteError? = null,
    /** Top 10: null = todavía sin datos; lista vacía = no hay jugadores publicados. */
    val topPlayers: List<PlayerEntry>? = null,
    /** Hay una carga del ranking en curso. */
    val isLoadingRanking: Boolean = false,
    /** Fallo de la última carga del ranking (se muestra en su tarjeta con «Reintentar»), o null. */
    val rankingError: RemoteError? = null,
    /** Bote común: null = todavía sin datos. */
    val pot: Pot? = null,
    val isLoadingPot: Boolean = false,
    /** Fallo de la última lectura del bote (se muestra en su tarjeta con «Reintentar»), o null. */
    val potError: RemoteError? = null,
    /** Hay un cobro del bote en curso: bloquea el botón, la flecha ← y el Atrás. */
    val isClaiming: Boolean = false,
    /** Resultado del último cobro pendiente de mostrar (aviso breve), o null. */
    val claimResult: ClaimResult? = null
)