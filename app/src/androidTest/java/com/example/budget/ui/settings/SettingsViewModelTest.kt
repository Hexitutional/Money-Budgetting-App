package com.example.budget.ui.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.budget.data.backup.BackupManager
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.prefs.SettingsRepository
import com.example.budget.domain.model.ThemeMode
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository
    private lateinit var database: BudgetDatabase
    private lateinit var viewModel: SettingsViewModel
    private lateinit var file: File

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.cacheDir, "settings-vm-test-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = SettingsRepository(dataStore)
        database = createTestDatabase()
        viewModel = SettingsViewModel(repository, BackupManager(database, repository))
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        database.close()
        scope.cancel()
        file.delete()
    }

    @Test
    fun defaults_areMyrAndSystemTheme() = runBlocking {
        val state = withTimeout(5_000) { viewModel.uiState.first() }

        assertEquals("MYR", state.currencyCode)
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
    }

    @Test
    fun reflectsValuesAlreadyStoredInRepository() = runBlocking {
        repository.setCurrencyCode("SGD")
        repository.setThemeMode(ThemeMode.LIGHT)

        val state = withTimeout(5_000) {
            viewModel.uiState.first { it.currencyCode == "SGD" && it.themeMode == ThemeMode.LIGHT }
        }

        assertEquals("SGD", state.currencyCode)
        assertEquals(ThemeMode.LIGHT, state.themeMode)
    }

    @Test
    fun onThemeSelected_persistsEveryMode() = runBlocking {
        for (mode in ThemeMode.entries) {
            viewModel.onThemeSelected(mode)
            val state = withTimeout(5_000) { viewModel.uiState.first { it.themeMode == mode } }
            assertEquals(mode, state.themeMode)
            assertEquals(mode, repository.themeMode.first())
        }
    }

    @Test
    fun currencyCodeIsReadOnlyStub_andTracksRepository() = runBlocking {
        val initial = withTimeout(5_000) { viewModel.uiState.first() }
        assertEquals(SettingsRepository.DEFAULT_CURRENCY, initial.currencyCode)

        repository.setCurrencyCode("USD")
        val updated = withTimeout(5_000) {
            viewModel.uiState.first { it.currencyCode == "USD" }
        }
        assertEquals("USD", updated.currencyCode)
        assertEquals(ThemeMode.SYSTEM, updated.themeMode)
    }
}
