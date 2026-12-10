package com.androdevs.luckysevens.domain

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 10/12/2026 at 23:0
 *Year: 2026
 */

/**
 * Estado de la sesión del jugador. Es una "sealed": solo puede ser uno de estos dos casos,
 * así que cada `when` que la use debe tratar los dos y el compilador avisa si falta uno.
 */
sealed interface SessionState {

    /** No hay sesión: el juego funciona igual, pero sin ranking ni bote (D-28). */
    data object SignedOut : SessionState

    /** Hay sesión. `uid` identifica la cuenta; `name` es el nombre de pila que se publica (D-25). */
    data class SignedIn(val uid: String, val name: String) : SessionState
}