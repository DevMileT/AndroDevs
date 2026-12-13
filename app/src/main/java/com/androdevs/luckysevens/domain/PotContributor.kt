package com.androdevs.luckysevens.domain

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 18:0
 *Year: 2026
 */

/**
 * Quien aporta al bote cuando se pierde un giro. GameViewModel solo conoce esta interfaz:
 * no sabe si hay red, sesión o Firebase detrás.
 */
interface PotContributor {
    /** Se llama tras cada derrota. No devuelve nada: la aportación es de mejor esfuerzo. */
    fun onLoss()
}

/** Valor por defecto: no hace nada. Así GameViewModel funciona igual en las pruebas. */
object NoOpPotContributor : PotContributor {
    override fun onLoss() = Unit
}