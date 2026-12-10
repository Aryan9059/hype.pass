package com.pass.hype.presentation.settings.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pass.hype.HypePass
import com.pass.hype.data.backup.BackupFile
import com.pass.hype.data.backup.BackupOptions
import com.pass.hype.data.backup.BackupRepository
import com.pass.hype.data.backup.BackupResult
import com.pass.hype.data.backup.RestoreResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An encrypted restore waiting for the PIN the file was made with. */
data class PinRequest(val uri: Uri, val replaceExisting: Boolean, val wrongAttempt: Boolean)

data class BackupUiState(
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val message: String? = null,
    val backups: List<BackupFile> = emptyList(),
    val isLoadingBackups: Boolean = true,
    val passwordCount: Int = 0,
    val cardCount: Int = 0,
    val pinRequest: PinRequest? = null
) {
    val isWorking: Boolean get() = isBackingUp || isRestoring
}

class BackupViewModel(
    private val repository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val passwords = repository.passwordCount()
            val cards = repository.cardCount()
            val backups = repository.listBackups()
            _uiState.update {
                it.copy(passwordCount = passwords, cardCount = cards, backups = backups, isLoadingBackups = false)
            }
        }
    }

    fun createBackup(options: BackupOptions, pin: String) {
        if (_uiState.value.isWorking) return
        if (options.encrypt && pin.isBlank()) {
            _uiState.update { it.copy(message = "Set an app PIN to encrypt backups") }
            return
        }
        _uiState.update { it.copy(isBackingUp = true) }
        viewModelScope.launch {
            val message = when (val result = repository.createBackup(options, pin)) {
                is BackupResult.Success -> result.message
                is BackupResult.Error -> result.message
            }
            _uiState.update { it.copy(isBackingUp = false, message = message) }
            refresh()
        }
    }

    /** [pinWasTyped]: the user entered this PIN, so a failure is reported as wrong. */
    fun restore(uri: Uri, pin: String, replaceExisting: Boolean, pinWasTyped: Boolean = false) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isRestoring = true, pinRequest = null) }
        viewModelScope.launch {
            val result = repository.restoreBackup(uri, pin, replaceExisting)
            _uiState.update {
                when (result) {
                    is RestoreResult.Success -> it.copy(
                        isRestoring = false,
                        message = "Restored ${result.passwordCount} passwords and ${result.cardCount} cards"
                    )
                    RestoreResult.WrongPin -> it.copy(
                        isRestoring = false,
                        pinRequest = PinRequest(uri, replaceExisting, wrongAttempt = pinWasTyped)
                    )
                    is RestoreResult.Error -> it.copy(isRestoring = false, message = result.message)
                }
            }
            refresh()
        }
    }

    fun delete(file: BackupFile) {
        viewModelScope.launch {
            if (!repository.deleteBackup(file.uri)) {
                _uiState.update { it.copy(message = "Couldn't delete that backup") }
            }
            refresh()
        }
    }

    fun dismissPinRequest() = _uiState.update { it.copy(pinRequest = null) }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repository = BackupRepository(
                        passwordDao = HypePass.passwordDatabase.passwordDao(),
                        cardDao = HypePass.cardDatabase.cardDao(),
                        context = context.applicationContext
                    )
                    return BackupViewModel(repository) as T
                }
            }
        }
    }
}
