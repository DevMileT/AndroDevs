package com.androdevs.luckysevens.domain

/**
 *Project: LuckySeven
 *Created by: Milena
 *On: 13/12/2026 at 14:14
 *Year: 2026
 */


/** Una fila del ranking. `uid` sirve para resaltar la fila del propio jugador. */
data class PlayerEntry(
    val uid: String,
    val name: String,
    val record: Int
)