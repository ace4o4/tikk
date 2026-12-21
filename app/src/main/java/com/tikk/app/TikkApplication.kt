package com.tikk.app

import android.app.Application
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.util.BloopSoundPlayer

class AppContainer(application: Application) {
    val database: TikkDatabase by lazy { TikkDatabase.create(application) }
    val progressCalculator: ProgressCalculator by lazy { ProgressCalculator() }
    val repository: TikkRepository by lazy { TikkRepository(database, progressCalculator) }
    val userPreferences: UserPreferences by lazy { UserPreferences(application) }
    val soundPlayer: BloopSoundPlayer by lazy { BloopSoundPlayer(application) }
}

class TikkApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
