package com.example.budget.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.local.seed.PresetSeedCallback

/** Creates an in-memory Budget database for instrumented tests. */
internal fun createTestDatabase(seedPresets: Boolean = true): BudgetDatabase {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val builder = Room.inMemoryDatabaseBuilder(context, BudgetDatabase::class.java)
    if (seedPresets) {
        builder.addCallback(PresetSeedCallback)
    }
    return builder.build()
}
