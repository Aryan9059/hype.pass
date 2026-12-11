package com.pass.hype.presentation.passwords

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import androidx. lifecycle. ViewModel
import androidx. lifecycle.viewModelScope
import com.pass.hype.HypePass
import com.pass.hype.data.room.model. Passwords
import kotlinx.coroutines. Dispatchers
import kotlinx.coroutines. launch
import kotlinx.coroutines.withContext

class PasswordViewModel :  ViewModel() {
    private val passwordDao = HypePass. passwordDatabase.passwordDao()

    val passwordsList: StateFlow<List<Passwords>> =
        passwordDao.getAllPasswords().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val trash: StateFlow<List<Passwords>> =
        passwordDao.getTrash().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addPassword(passwords: Passwords) {
        viewModelScope.launch(Dispatchers.IO) {
            passwordDao.upsertPassword(passwords)
        }
    }

    fun updatePassword(passwords: Passwords) {
        viewModelScope.launch(Dispatchers.IO) {
            passwordDao. upsertPassword(
                passwords.copy(
                    editTime = System.currentTimeMillis().toString(),
                    edited = true
                )
            )
        }
    }

    fun deletePassword(passwordId:  Int) {
        viewModelScope.launch(Dispatchers. IO) {
            passwordDao.moveToTrash(passwordId)
        }
    }

    fun restore(passwordId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            passwordDao.restore(passwordId)
        }
    }

    fun deleteForever(passwordId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            passwordDao.deletePassword(passwordId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch(Dispatchers.IO) {
            passwordDao.emptyTrash()
        }
    }

    suspend fun getPasswordById(passwordId: Int): Passwords? {
        return withContext(Dispatchers. IO) {
            passwordDao.getPasswordById(passwordId)
        }
    }
}