package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.AppCategory
import com.example.data.model.AppNotification
import com.example.data.model.AppStatus
import com.example.data.model.BlockedUser
import com.example.data.model.DailyCheckIn
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.SparksTransaction
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.model.TrustHistoryEntry
import com.example.data.model.UserAccount
import com.example.data.model.UserReport
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.repository.AppRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.PackRepository
import com.example.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val currentUserId: String,
    private val userRepository: UserRepository,
    private val appRepository: AppRepository,
    private val packRepository: PackRepository,
    private val communityRepository: CommunityRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val userAccount: StateFlow<UiState<UserAccount?>> =
        userRepository.observeUserAccount(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load user profile")

    val publishedApps: StateFlow<UiState<List<SubmittedApp>>> =
        appRepository.observePublishedApps()
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load community apps")

    val myApps: StateFlow<UiState<List<SubmittedApp>>> =
        appRepository.observeMyApps(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load your apps")

    val availablePacks: StateFlow<UiState<List<TestingPack>>> =
        packRepository.observeAvailablePacks()
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load testing packs")

    val myPacks: StateFlow<UiState<List<TestingPack>>> =
        packRepository.observeMyPacks(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load your packs")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        userRepository.observeNotifications(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load notifications")

    val sparksTransactions: StateFlow<UiState<List<SparksTransaction>>> =
        userRepository.observeSparksTransactions(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load Sparks history")

    val trustHistory: StateFlow<UiState<List<TrustHistoryEntry>>> =
        userRepository.observeTrustHistory(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load Trust Score history")

    val allCheckIns: StateFlow<UiState<List<DailyCheckIn>>> =
        packRepository.observeAllUserCheckIns(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load check-in history")

    val userFeedback: StateFlow<UiState<List<TestingFeedback>>> =
        packRepository.observeUserFeedback(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load feedback history")

    val blockedUsers: StateFlow<UiState<List<BlockedUser>>> =
        communityRepository.observeBlockedUsers(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load blocked users")

    val myReports: StateFlow<UiState<List<UserReport>>> =
        communityRepository.observeMyReports(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load submitted reports")

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun showMessage(message: String) {
        _actionMessage.value = message
    }

    suspend fun createInitialProfile(
        displayName: String,
        email: String,
        avatarUrl: String,
        bio: String,
        ageConfirmed18Plus: Boolean,
        privacyConsentAccepted: Boolean
    ): Result<Unit> = userRepository.createUserProfile(
        displayName = displayName,
        email = email,
        avatarUrl = avatarUrl,
        bio = bio,
        ageConfirmed18Plus = ageConfirmed18Plus,
        privacyConsentAccepted = privacyConsentAccepted
    )

    suspend fun updateProfile(displayName: String, bio: String, avatarUrl: String): Result<Unit> =
        userRepository.updateProfile(
            displayName = displayName,
            bio = bio,
            avatarUrl = avatarUrl,
            hideBioPublicly = preferences.value.hideBioFromPublic
        )

    suspend fun submitApp(
        appName: String,
        developerName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        category: AppCategory,
        testingInstructions: String,
        testingContact: String,
        iconBase64: String,
        status: AppStatus
    ): Result<String> = appRepository.submitApp(
        appName = appName,
        developerName = developerName,
        packageName = packageName,
        playStoreUrl = playStoreUrl,
        description = description,
        category = category,
        testingInstructions = testingInstructions,
        testingContact = testingContact,
        iconBase64 = iconBase64,
        status = status
    )

    suspend fun updateApp(
        appId: String,
        appName: String,
        developerName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        category: AppCategory,
        testingInstructions: String,
        testingContact: String,
        iconBase64: String,
        status: AppStatus
    ): Result<Unit> = appRepository.updateApp(
        appId = appId,
        appName = appName,
        developerName = developerName,
        packageName = packageName,
        playStoreUrl = playStoreUrl,
        description = description,
        category = category,
        testingInstructions = testingInstructions,
        testingContact = testingContact,
        iconBase64 = iconBase64,
        status = status
    )

    fun deleteApp(appId: String) {
        viewModelScope.launch {
            appRepository.deleteApp(appId)
                .onSuccess { _actionMessage.value = "App listing removed." }
                .onFailure { _actionMessage.value = friendlyFirestoreMessage(it, "Unable to delete app.") }
        }
    }

    suspend fun createTestingPack(app: SubmittedApp, packTitle: String): Result<String> {
        val account = (userAccount.value as? UiState.Success)?.data
        return packRepository.createTestingPack(
            displayName = account?.displayName ?: "Developer",
            avatarUrl = account?.avatarUrl ?: "",
            app = app,
            packTitle = packTitle
        )
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { userRepository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        viewModelScope.launch { userRepository.markAllNotificationsRead(unreadIds) }
    }

    fun unblockUser(blockedUserId: String) {
        viewModelScope.launch {
            communityRepository.unblockUser(blockedUserId)
                .onSuccess { _actionMessage.value = "User unblocked." }
                .onFailure { _actionMessage.value = friendlyFirestoreMessage(it, "Unable to unblock user.") }
        }
    }

    suspend fun submitReport(
        targetType: ReportTargetType,
        targetId: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> = communityRepository.submitReport(targetType, targetId, reason, details)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { preferencesManager.setLanguageCode(code) }
    }

    fun setNotificationPreference(key: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.updateNotificationPreference(key, enabled)
            if (key == "master") {
                userRepository.updateNotificationsEnabled(enabled)
            }
        }
    }

    fun setHideBioFromPublic(hide: Boolean) {
        viewModelScope.launch {
            preferencesManager.setHideBioFromPublic(hide)
            val account = (userAccount.value as? UiState.Success)?.data ?: return@launch
            userRepository.updateProfile(account.displayName, account.bio, account.avatarUrl, hide)
        }
    }

    suspend fun deleteAccount(): Result<Unit> = userRepository.deleteAccountAndData()
}
