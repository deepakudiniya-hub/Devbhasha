package com.example.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.components.SessionController
import com.example.ui.models.SadhakItem
import com.example.utils.SessionType

/**
 * Activity-scoped ViewModel that preserves active consultation UI state and
 * live [SessionController] instances across configuration changes (e.g. screen rotation).
 */
class ConsultationViewModel : ViewModel() {
    var currentView by mutableStateOf("today")
    var selectedCategoryId by mutableStateOf<String?>(null)
    var selectedCardId by mutableStateOf<String?>(null)
    var showHelpSupportScreen by mutableStateOf(false)

    var activeChatSadhak by mutableStateOf<SadhakItem?>(null)
    var chatPrefill by mutableStateOf("")
    var activeCallingSadhak by mutableStateOf<SadhakItem?>(null)
    var activeCallingSessionType by mutableStateOf(SessionType.CALL_PER_MIN)

    var showPreConsultationWarningSheet by mutableStateOf(false)
    var pendingConsultationSadhak by mutableStateOf<SadhakItem?>(null)
    var pendingConsultationType by mutableStateOf("chat")

    private val controllers = mutableMapOf<String, SessionController>()

    fun getOrCreateSessionController(
        type: SessionType,
        providerId: String
    ): SessionController {
        val key = "${type.name}:$providerId"
        val existing = controllers[key]
        if (existing != null && !existing.isEnded) {
            return existing
        }
        val created = SessionController(type, providerId, viewModelScope)
        controllers[key] = created
        return created
    }

    fun removeSessionController(type: SessionType, providerId: String) {
        val key = "${type.name}:$providerId"
        controllers.remove(key)
    }

    override fun onCleared() {
        super.onCleared()
        controllers.values.forEach { it.end() }
        controllers.clear()
    }
}
