package com.androdevs.luckysevens.domain

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 18:0
 *Year: 2026
 */

/** Último cobro del bote: quién y cuánto. */
data class LastClaim(val uid: String, val name: String, val amount: Int)

/** Estado del bote común. lastClaim es null hasta que alguien lo cobra por primera vez. */
data class Pot(val amount: Int, val lastClaim: LastClaim?)

/**
 * Cifras del bote. Están también en las reglas de seguridad de Firebase: si cambian allí,
 * hay que cambiarlas aquí.
 */
object PotConstants {
    /** Lo que suma cada derrota. */
    const val CONTRIBUTION = 10

    /** Importe mínimo para poder cobrarlo. */
    const val MIN_CLAIM = 200

    /** Importe al que vuelve tras un cobro. */
    const val BASE = 100
}
/** Resultado de intentar cobrar el bote. */
sealed interface ClaimResult {
    /** El servidor aceptó el cobro: estas son las monedas que corresponden al jugador. */
    data class Claimed(val amount: Int) : ClaimResult

    /** Otro jugador cobró antes (el bote ya no llega al mínimo). No es un error. */
    data object AlreadyClaimed : ClaimResult
}