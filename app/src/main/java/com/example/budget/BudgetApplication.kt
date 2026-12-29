package com.example.budget

import android.app.Application
import com.example.budget.ui.components.SoundEffects
import dagger.hilt.android.HiltAndroidApp

/** Application class that initialises Hilt dependency injection and UI sounds. */
@HiltAndroidApp
class BudgetApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SoundEffects.init(this)
    }
}
