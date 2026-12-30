package com.example.budget.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
class MainViewModelTest {
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository
    private lateinit var viewModel: MainViewModel
    private lateinit var file: File

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.cacheDir, "main-vm-test-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) viewModel.viewModelScope.cancel()
        scope.cancel()
        file.delete()
    }

    @Test
    fun themeMode_emitsStoredPreference() = runBlocking {
        repository.setThemeMode(ThemeMode.LIGHT)
        viewModel = MainViewModel(repository)

        val mode = withTimeout(5_000) {
            viewModel.themeMode.first { it == ThemeMode.LIGHT }
        }

        assertEquals(ThemeMode.LIGHT, mode)
    }

    @Test
    fun themeMode_tracksPreferenceChanges() = runBlocking {
        viewModel = MainViewModel(repository)
        withTimeout(5_000) { viewModel.themeMode.first { it == ThemeMode.SYSTEM } }

        repository.setThemeMode(ThemeMode.DARK)

        val mode = withTimeout(5_000) {
            viewModel.themeMode.first { it == ThemeMode.DARK }
        }
        assertEquals(ThemeMode.DARK, mode)
    }
}
