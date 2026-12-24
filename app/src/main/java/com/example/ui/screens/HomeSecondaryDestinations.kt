package com.example.ui.screens

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.ui.models.SadhakItem
import com.example.ui.models.WalletTransaction
import com.example.ui.theme.LocalDarkTheme
import com.example.utils.RazorpayPaymentManager
import com.example.utils.ThemePreferencesManager
import com.example.utils.UserSession
import com.example.utils.WalletRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
internal fun HomeSecondaryDestination(
    view: String,
    targetUserDocId: String,
    userDisplayName: String,
    userEmail: String,
    userSession: UserSession,
    walletBalance: Double?,
    walletTransactions: List<WalletTransaction>,
    isFirstRechargeEligible: Boolean,
    selectedCardId: String?,
    saadhakList: List<SadhakItem>,
    isHindi: Boolean,
    language: String,
    onNavigateView: (String) -> Unit,
    onShowGuestAuth: (String) -> Unit,
    onShowRechargeSheet: () -> Unit,
    onShowHelpSupport: () -> Unit,
    onLogoutClick: () -> Unit,
    onThemeToggle: ((Boolean) -> Unit)?,
    onSetChatPrefill: (String) -> Unit,
    onStartConsultation: (SadhakItem, String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    when (view) {
        "wallet" -> {
            BentoEditorialWalletScreen(
                balanceAmount = walletBalance,
                onBackClick = { onNavigateView("today") },
                onAddMoneyClick = {
                    val isGuest = targetUserDocId.isBlank() ||
                        targetUserDocId == "guest_explorer" ||
                        FirebaseAuth.getInstance().currentUser == null
                    if (isGuest) onShowGuestAuth("wallet") else onShowRechargeSheet()
                },
                onGiftClick = null,
                isHindi = isHindi,
                language = language,
                transactions = walletTransactions,
                onRechargeWithAmount = { addedAmt ->
                    val isGuest = targetUserDocId.isBlank() ||
                        targetUserDocId == "guest_explorer" ||
                        FirebaseAuth.getInstance().currentUser == null
                    if (isGuest) {
                        onShowGuestAuth("wallet")
                    } else {
                        val activity = context as? Activity
                        if (activity != null) {
                            val expectedBonus = if (isFirstRechargeEligible && addedAmt >= WalletRepository.FIRST_RECHARGE_MIN_RUPEES) {
                                WalletRepository.FIRST_RECHARGE_BONUS_RUPEES.toDouble()
                            } else {
                                0.0
                            }
                            RazorpayPaymentManager.startRechargePayment(
                                activity = activity,
                                amount = addedAmt.toDouble(),
                                userId = targetUserDocId,
                                userName = userDisplayName,
                                userPhone = userSession.getPhoneNumber(),
                                userEmail = userEmail,
                                expectedBonusRupees = expectedBonus
                            )
                        } else {
                            onShowRechargeSheet()
                        }
                    }
                }
            )
        }

        "topic_faq" -> {
            TopicFaqScreen(
                topicId = selectedCardId ?: "family",
                userId = targetUserDocId,
                onBackClick = { onNavigateView("today") },
                onRequestLogin = { onShowGuestAuth("consultation") },
                onChatWithSadhak = { sadhak, prefill ->
                    onSetChatPrefill(prefill)
                    onStartConsultation(sadhak, "chat")
                }
            )
        }

        "firestore_card" -> {
            FirestoreCardDetailScreen(
                cardId = selectedCardId ?: "family",
                onBackClick = { onNavigateView("today") },
                onStartChat = { sadhak -> onStartConsultation(sadhak, "chat") },
                onStartCall = { sadhak -> onStartConsultation(sadhak, "call") },
                sadhaks = saadhakList,
                isHindi = isHindi,
                language = language
            )
        }

        "profile" -> {
            UserProfileScreen(
                userId = targetUserDocId,
                userNameInitial = userDisplayName,
                onBackClick = { onNavigateView("today") },
                onOpenSettings = { onNavigateView("settings") }
            )
        }

        "settings" -> {
            SettingsScreen(
                userId = targetUserDocId,
                userNameInitial = userDisplayName,
                onBackClick = { onNavigateView("profile") },
                onLogoutClick = onLogoutClick,
                onOpenHelpSupport = onShowHelpSupport,
                isDarkTheme = LocalDarkTheme.current,
                onThemeToggle = { enabled ->
                    if (onThemeToggle != null) {
                        onThemeToggle(enabled)
                    } else {
                        coroutineScope.launch {
                            ThemePreferencesManager.getInstance(context).setDarkMode(enabled)
                        }
                    }
                }
            )
        }

        "consultation_history" -> {
            ConsultationHistoryScreen(
                userId = targetUserDocId,
                onBackClick = { onNavigateView("profile") },
                sadhaks = saadhakList,
                isHindi = isHindi,
                onReconsultClick = { sadhak, sessionType ->
                    onStartConsultation(sadhak, sessionType)
                }
            )
        }
    }
}
