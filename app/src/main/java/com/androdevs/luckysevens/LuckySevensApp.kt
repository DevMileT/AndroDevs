package com.androdevs.luckysevens

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 01/11/2026 at 22:0
 *Year: 2026
 */

import android.app.Application
import com.androdevs.luckysevens.data.GameDatabaseHelper
import com.androdevs.luckysevens.data.GameRepositoryImpl
import com.androdevs.luckysevens.data.HistoryRepositoryImpl
import com.androdevs.luckysevens.domain.BonusRules
import com.androdevs.luckysevens.domain.DateProvider
import com.androdevs.luckysevens.domain.GameEngine
import com.androdevs.luckysevens.domain.GameRepository
import com.androdevs.luckysevens.domain.HistoryRepository
import com.androdevs.luckysevens.domain.RandomReelGenerator
import com.androdevs.luckysevens.domain.SystemDateProvider
import com.androdevs.luckysevens.data.AppPreferences
import com.androdevs.luckysevens.notifications.WinNotifications
import com.androdevs.luckysevens.data.remote.OnlineRepositoryImpl
import com.androdevs.luckysevens.domain.OnlineRepository
import com.androdevs.luckysevens.data.remote.createRankingApi
import com.androdevs.luckysevens.data.remote.OnlinePotContributor
import com.androdevs.luckysevens.domain.PotContributor

/**
 * Punto único donde se crean el helper de SQLite y los repositorios: una
 * sola instancia por proceso.
 */
class LuckySevensApp : Application() {

    private val dateProvider: DateProvider by lazy { SystemDateProvider() }
    private val helper: GameDatabaseHelper by lazy { GameDatabaseHelper(this) }

    val gameRepository: GameRepository by lazy {
        GameRepositoryImpl(helper, GameEngine(RandomReelGenerator()), dateProvider = dateProvider)
    }
    val historyRepository: HistoryRepository by lazy { HistoryRepositoryImpl(helper) }
    val bonusRules: BonusRules by lazy { BonusRules(dateProvider) }
    val appPreferences: AppPreferences by lazy { AppPreferences(this) }
    val onlineRepository: OnlineRepository by lazy { OnlineRepositoryImpl(createRankingApi()) }
    val potContributor: PotContributor by lazy { OnlinePotContributor(onlineRepository) }
    override fun onCreate() {
        super.onCreate()
        // Android exige el canal antes de publicar notificaciones: se crea al arrancar.
        WinNotifications.createChannel(this)
    }
}