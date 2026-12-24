package com.example.utils

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UserSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val userSession = UserSession(application)

    private val _avatarId = MutableStateFlow(globalAvatarIdFlow.value)
    val avatarId: StateFlow<String> = _avatarId.asStateFlow()

    private val _userName = MutableStateFlow("Devotee")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                userSession.warmUpSessionCache()
            }
            refreshSession()
        }
    }

    fun updateAvatarId(newAvatarId: String) {
        userSession.setAvatarId(newAvatarId)
        _avatarId.value = userSession.getAvatarId()
        globalAvatarIdFlow.value = userSession.getAvatarId()
    }

    fun updateUserName(name: String) {
        val uid = userSession.getUserId()
        userSession.saveUserSessionWithRole(
            userName = name,
            isLoggedIn = userSession.isLoggedIn(),
            userId = uid,
            phoneNumber = userSession.getPhoneNumber(),
            role = userSession.getUserRole()
        )
        _userName.value = userSession.getUserName()
    }

    fun refreshSession() {
        _avatarId.value = userSession.getAvatarId()
        _userName.value = userSession.getUserName()
        _isLoggedIn.value = userSession.isLoggedIn()
        globalAvatarIdFlow.value = userSession.getAvatarId()
    }

    companion object {
        val globalAvatarIdFlow = MutableStateFlow("")
    }
}
