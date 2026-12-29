package com.example.budget

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application class that initialises Hilt dependency injection. */
@HiltAndroidApp
class BudgetApplication : Application()
