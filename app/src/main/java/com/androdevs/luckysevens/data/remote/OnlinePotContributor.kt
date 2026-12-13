package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 18:0
 *Year: 2026
 */

import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.domain.PotContributor
import io.reactivex.rxjava3.schedulers.Schedulers

/** Aporta de verdad al bote a través del repositorio online. */
class OnlinePotContributor(private val onlineRepository: OnlineRepository) : PotContributor {

    override fun onLoss() {
        // Mejor esfuerzo: no se espera la respuesta y los fallos se ignoran (se declara).
        onlineRepository.addToPot()
            .subscribeOn(Schedulers.io())
            .subscribe({ }, { })
    }
}