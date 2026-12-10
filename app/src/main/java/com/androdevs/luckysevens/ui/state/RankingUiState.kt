package com.androdevs.luckysevens.ui.state

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 11/12/2026 at 00:5
 *Year: 2026
 */

import com.androdevs.luckysevens.domain.RemoteError
import com.androdevs.luckysevens.domain.SessionState

/**
 * Estado de lo online. Por ahora solo la sesión (Fase 4); el ranking y el bote se añadirán después.
 *
 * session es null mientras se espera la primera respuesta de Firebase Auth (D-37): la
 * pantalla debe mostrar "Cargando" y no decidir todavía si ofrece iniciar sesión.
 */
data class RankingUiState(
    val session: SessionState? = null,
    /** Hay un inicio de sesión en curso (cambio del token por la sesión). Evita dobles pulsaciones. */
    val isSigningIn: Boolean = false,
    /** Último fallo pendiente de mostrar, o null. */
    val error: RemoteError? = null
)