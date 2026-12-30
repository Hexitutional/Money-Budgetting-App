package com.example.budget.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.prefs.SettingsRepository
import com.example.budget.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** UI state for the Settings tab. */
data class SettingsUiState(
    val currencyCode: String = SettingsRepository.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** ViewModel for the Settings tab backed by [SettingsRepository]. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.currencyCode,
        settingsRepository.themeMode,
    ) { currencyCode, themeMode ->
        SettingsUiState(currencyCode = currencyCode, themeMode = themeMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    /** Persists the selected theme mode. */
    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }
}
