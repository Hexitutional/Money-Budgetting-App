package com.example.budget.ui.settings

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.R
import com.example.budget.data.backup.BackupFormatException
import com.example.budget.data.backup.BackupManager
import com.example.budget.data.prefs.SettingsRepository
import com.example.budget.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** UI state for the Settings tab. */
data class SettingsUiState(
    val currencyCode: String = SettingsRepository.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** One-off result of an export or import, shown as a snackbar. */
sealed interface BackupStatus {
    data object Idle : BackupStatus
    data class Finished(@StringRes val messageRes: Int, val isError: Boolean) : BackupStatus
}

/** ViewModel for the Settings tab backed by [SettingsRepository] and [BackupManager]. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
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

    private val _backupStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val backupStatus: StateFlow<BackupStatus> = _backupStatus.asStateFlow()

    /** Persists the selected theme mode. */
    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    /** Writes a JSON backup of all data to the document at [uri]. */
    fun exportTo(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = try {
                val json = backupManager.exportJson()
                val written = withContext(Dispatchers.IO) {
                    val stream = runCatching {
                        context.contentResolver.openOutputStream(uri, "wt")
                    }.getOrNull() ?: context.contentResolver.openOutputStream(uri)
                    stream?.bufferedWriter()?.use { writer ->
                        writer.write(json)
                        true
                    } ?: false
                }
                if (written) {
                    BackupStatus.Finished(R.string.settings_export_success, isError = false)
                } else {
                    BackupStatus.Finished(R.string.settings_export_failed, isError = true)
                }
            } catch (e: Exception) {
                BackupStatus.Finished(R.string.settings_export_failed, isError = true)
            }
        }
    }

    /** Reads a JSON backup from [uri] and replaces all data, or reports an error. */
    fun importFrom(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw BackupFormatException("Cannot open file")
                }
                backupManager.importJson(text)
                BackupStatus.Finished(R.string.settings_import_success, isError = false)
            } catch (e: BackupFormatException) {
                BackupStatus.Finished(R.string.settings_import_invalid, isError = true)
            } catch (e: Exception) {
                BackupStatus.Finished(R.string.settings_import_failed, isError = true)
            }
        }
    }

    /** Clears the one-off backup result after the snackbar has consumed it. */
    fun onBackupStatusShown() {
        _backupStatus.value = BackupStatus.Idle
    }
}
