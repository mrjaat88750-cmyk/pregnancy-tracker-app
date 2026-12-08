package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.db.LocalTestTimerEntity
import com.example.data.local.db.TestCircleDao
import com.example.data.model.AppCategory
import com.example.data.model.AppNotification
import com.example.data.model.AppStats
import com.example.data.model.AppStatus
import com.example.data.model.BlockedUser
import com.example.data.model.DailyCheckIn
import com.example.data.model.InstallVerification
import com.example.data.model.PackMember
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
import com.example.ui.i18n.LocalizedExtras
import com.example.ui.i18n.localizedExtrasForCode
import com.example.util.AppVerificationHelper
import com.example.util.ReviewScreenshotVerifier
import com.google.firebase.Timestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class HomeTestProgress(
    val step1Installed: Boolean = false,
    val activeSessionStartedAtMillis: Long? = null,
    val accumulatedSeconds: Int = 0,
    val step2Completed: Boolean = false,
    val verifiedReviewHash: String = "",
    val ocrSnippet: String = "",
    val isVerifyingScreenshot: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
) {
    fun currentSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val activeDelta = activeSessionStartedAtMillis?.let {
            ((nowMillis - it) / 1000L).toInt().coerceAtLeast(0)
        } ?: 0
        return (accumulatedSeconds + activeDelta).coerceAtLeast(0)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val currentUserId: String,
    private val userRepository: UserRepository,
    private val appRepository: AppRepository,
    private val packRepository: PackRepository,
    private val communityRepository: CommunityRepository,
    private val preferencesManager: PreferencesManager,
    private val localDao: TestCircleDao? = null
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val userAccount: StateFlow<UiState<UserAccount?>> =
        userRepository.observeUserAccount(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load user profile")

    val appStats: StateFlow<UiState<AppStats?>> =
        userRepository.observeAppStats()
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load app stats")

    private val _publishedAppsLimit = MutableStateFlow(25L)
    val publishedAppsLimit: StateFlow<Long> = _publishedAppsLimit.asStateFlow()

    val publishedApps: StateFlow<UiState<List<SubmittedApp>>> =
        _publishedAppsLimit
            .flatMapLatest { limit -> appRepository.observePublishedApps(limit) }
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load community apps")

    fun loadMorePublishedApps() {
        _publishedAppsLimit.update { (it + 25L).coerceAtMost(150L) }
    }

    val myApps: StateFlow<UiState<List<SubmittedApp>>> =
        appRepository.observeMyApps(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load your apps")

    val availablePacks: StateFlow<UiState<List<TestingPack>>> =
        packRepository.observeAvailablePacks()
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load testing packs")

    val myPacks: StateFlow<UiState<List<TestingPack>>> =
        packRepository.observeMyPacks(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load your packs")

    val allPackMembers: StateFlow<UiState<List<PackMember>>> =
        packRepository.observeAllAcceptedPackMembers()
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load group members")

    val notifications: StateFlow<UiState<List<AppNotification>>> = run {
        val cloudFlow = userRepository.observeNotifications(currentUserId, 25L)
        val localFlow = localDao?.observeNotifications(currentUserId)
        if (localFlow != null) {
            combine(cloudFlow, localFlow) { cloudList, localList ->
                val mappedLocal = localList.map { entity ->
                    AppNotification(
                        id = entity.id,
                        userId = entity.userId,
                        type = entity.type,
                        title = entity.title,
                        body = entity.body,
                        relatedId = entity.relatedId,
                        sparksAmount = entity.sparksAmount,
                        readFlag = entity.readFlag,
                        createdAt = Timestamp(Date(entity.createdAtMillis))
                    )
                }
                (mappedLocal + cloudList)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        } else {
            cloudFlow
        }
    }.asUiStateFlow(viewModelScope, "MainVM", "Failed to load notifications")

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

    val myInstallVerifications: StateFlow<UiState<List<InstallVerification>>> =
        appRepository.observeMyInstallVerifications(currentUserId)
            .asUiStateFlow(viewModelScope, "MainVM", "Failed to load install verifications")

    private val _homeTestProgress = MutableStateFlow<Map<String, HomeTestProgress>>(emptyMap())
    val homeTestProgress: StateFlow<Map<String, HomeTestProgress>> = _homeTestProgress.asStateFlow()

    private var lastSyncAtMillis: Long = 0L

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        if (localDao != null) {
            viewModelScope.launch {
                val savedTimers = runCatching { localDao.observeTimersForUser(currentUserId).firstOrNull().orEmpty() }
                    .getOrDefault(emptyList())
                if (savedTimers.isNotEmpty()) {
                    _homeTestProgress.update { currentMap ->
                        val restored = savedTimers.associate { entity ->
                            entity.appId to HomeTestProgress(
                                step1Installed = entity.step1Installed,
                                activeSessionStartedAtMillis = entity.activeSessionStartedAtMillis.takeIf { it > 0L },
                                accumulatedSeconds = entity.accumulatedSeconds,
                                step2Completed = entity.step2Completed,
                                verifiedReviewHash = entity.verifiedReviewHash,
                                ocrSnippet = entity.ocrSnippet
                            )
                        }
                        restored + currentMap
                    }
                }
            }
        }
    }

    private fun persistTimerProgress(appId: String, progress: HomeTestProgress) {
        val dao = localDao ?: return
        viewModelScope.launch {
            runCatching {
                dao.upsertTimer(
                    LocalTestTimerEntity(
                        userId = currentUserId,
                        appId = appId,
                        step1Installed = progress.step1Installed,
                        activeSessionStartedAtMillis = progress.activeSessionStartedAtMillis ?: 0L,
                        accumulatedSeconds = progress.accumulatedSeconds,
                        step2Completed = progress.step2Completed,
                        verifiedReviewHash = progress.verifiedReviewHash,
                        ocrSnippet = progress.ocrSnippet,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun extras(): LocalizedExtras = localizedExtrasForCode(preferences.value.languageCode)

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

    suspend fun completeGroupOnboarding(): Result<Unit> = userRepository.completeGroupOnboarding()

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
        iconUrl: String = "",
        status: AppStatus,
        requiresTestLogin: Boolean = false,
        testLoginEmail: String = "",
        testLoginPassword: String = "",
        playConsoleSetupCompleted: Boolean = true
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
        iconUrl = iconUrl,
        status = status,
        requiresTestLogin = requiresTestLogin,
        testLoginEmail = testLoginEmail,
        testLoginPassword = testLoginPassword,
        playConsoleSetupCompleted = playConsoleSetupCompleted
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
        iconUrl: String = "",
        status: AppStatus,
        requiresTestLogin: Boolean = false,
        testLoginEmail: String = "",
        testLoginPassword: String = "",
        playConsoleSetupCompleted: Boolean = true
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
        iconUrl = iconUrl,
        status = status,
        requiresTestLogin = requiresTestLogin,
        testLoginEmail = testLoginEmail,
        testLoginPassword = testLoginPassword,
        playConsoleSetupCompleted = playConsoleSetupCompleted
    )

    fun deleteApp(appId: String) {
        val x = extras()
        viewModelScope.launch {
            appRepository.deleteApp(appId)
                .onSuccess { _actionMessage.value = x.appListingRemoved }
                .onFailure { _actionMessage.value = friendlyFirestoreMessage(it, x.unableToDeleteApp) }
        }
    }

    suspend fun joinTestingQueue(app: SubmittedApp): Result<String> {
        val account = (userAccount.value as? UiState.Success)?.data
        return packRepository.joinTestingQueueWithApp(
            app = app,
            displayName = account?.displayName?.ifBlank { extras().developerFallbackLabel } ?: extras().developerFallbackLabel,
            avatarUrl = account?.avatarUrl ?: ""
        )
    }

    suspend fun recordAppInstall(app: SubmittedApp, packId: String?): Result<Boolean> {
        val account = (userAccount.value as? UiState.Success)?.data
        return appRepository.recordAppInstallAndAwardSparks(
            app = app,
            packId = packId,
            testerName = account?.displayName?.ifBlank { extras().developerFallbackLabel } ?: extras().developerFallbackLabel
        )
    }

    suspend fun listAppInQuickAppsFreePlan(app: SubmittedApp): Result<Unit> =
        appRepository.listAppInQuickAppsFreePlan(app)

    fun verifyHomeAppStep1Installed(context: Context, app: SubmittedApp): Boolean {
        val x = extras()
        val installed = AppVerificationHelper.isPackageInstalled(context, app.packageName)
        val current = _homeTestProgress.value[app.id] ?: HomeTestProgress()
        val next = current.copy(
            step1Installed = installed,
            errorMessage = if (installed) null else String.format(x.step1NotDetectedFormat, app.packageName)
        )
        _homeTestProgress.update { it + (app.id to next) }
        persistTimerProgress(app.id, next)
        if (installed) {
            _actionMessage.value = x.step1VerifiedToast
        }
        return installed
    }

    fun startHomeAppStep2Session(context: Context, app: SubmittedApp): Boolean {
        val x = extras()
        val installed = AppVerificationHelper.isPackageInstalled(context, app.packageName)
        if (!installed) {
            val current = _homeTestProgress.value[app.id] ?: HomeTestProgress()
            val next = current.copy(
                step1Installed = false,
                activeSessionStartedAtMillis = null,
                errorMessage = String.format(x.installBefore30sFormat, app.appName)
            )
            _homeTestProgress.update { it + (app.id to next) }
            persistTimerProgress(app.id, next)
            return false
        }
        val launched = AppVerificationHelper.launchInstalledApp(context, app.packageName)
        val current = _homeTestProgress.value[app.id] ?: HomeTestProgress()
        val next = current.copy(
            step1Installed = true,
            activeSessionStartedAtMillis = current.activeSessionStartedAtMillis ?: System.currentTimeMillis(),
            errorMessage = if (launched) null else String.format(x.openAppManuallyFormat, app.appName)
        )
        _homeTestProgress.update { it + (app.id to next) }
        persistTimerProgress(app.id, next)
        return launched
    }

    fun refreshHomeAppStep2Timer(context: Context, app: SubmittedApp) {
        val current = _homeTestProgress.value[app.id] ?: return
        if (!current.step1Installed && !AppVerificationHelper.isPackageInstalled(context, app.packageName)) return
        val total = current.currentSeconds()
        if (total >= AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED && !current.step2Completed) {
            val stillInstalled = AppVerificationHelper.isPackageInstalled(context, app.packageName)
            val x = extras()
            val next = current.copy(
                step1Installed = stillInstalled,
                accumulatedSeconds = total,
                activeSessionStartedAtMillis = null,
                step2Completed = stillInstalled,
                errorMessage = if (stillInstalled) null else x.uninstalledBeforeCompletion
            )
            _homeTestProgress.update { it + (app.id to next) }
            persistTimerProgress(app.id, next)
        }
    }

    fun verifyReviewScreenshot(context: Context, app: SubmittedApp, uri: Uri) {
        val x = extras()
        val current = _homeTestProgress.value[app.id] ?: HomeTestProgress()
        _homeTestProgress.update {
            it + (app.id to current.copy(isVerifyingScreenshot = true, errorMessage = null))
        }
        viewModelScope.launch {
            ReviewScreenshotVerifier.verifyAndHash(context, uri)
                .onSuccess { verified ->
                    val updated = (_homeTestProgress.value[app.id] ?: current).copy(
                        verifiedReviewHash = verified.sha256Hash,
                        ocrSnippet = verified.ocrSnippet,
                        isVerifyingScreenshot = false,
                        errorMessage = null
                    )
                    _homeTestProgress.update { it + (app.id to updated) }
                    persistTimerProgress(app.id, updated)
                    _actionMessage.value = String.format(
                        x.step3ScreenshotVerifiedFormat,
                        verified.sha256Hash.take(10)
                    )
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: x.errReviewScreenshotOcrFailed
                    _homeTestProgress.update {
                        val latest = it[app.id] ?: current
                        it + (app.id to latest.copy(
                            verifiedReviewHash = "",
                            ocrSnippet = "",
                            isVerifyingScreenshot = false,
                            errorMessage = msg
                        ))
                    }
                    _actionMessage.value = msg
                }
        }
    }

    fun completeHomeAppStep3Review(context: Context, app: SubmittedApp) {
        val x = extras()
        val progress = _homeTestProgress.value[app.id] ?: HomeTestProgress()
        val elapsed = progress.currentSeconds()
        if (!AppVerificationHelper.isPackageInstalled(context, app.packageName)) {
            _homeTestProgress.update { map ->
                map + (app.id to progress.copy(step1Installed = false, errorMessage = x.mustRemainInstalled))
            }
            return
        }
        if (!progress.step2Completed && elapsed < AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED) {
            val remaining = AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED - elapsed
            _homeTestProgress.update { map ->
                map + (app.id to progress.copy(errorMessage = String.format(x.keepTestingMoreFormat, app.appName, remaining)))
            }
            return
        }
        if (progress.verifiedReviewHash.isBlank()) {
            _homeTestProgress.update { map ->
                map + (app.id to progress.copy(step2Completed = true, errorMessage = x.reviewScreenshotRequiredHint))
            }
            return
        }
        _homeTestProgress.update { map ->
            map + (app.id to progress.copy(step2Completed = true, isSubmitting = true, errorMessage = null))
        }
        viewModelScope.launch {
            val account = (userAccount.value as? UiState.Success)?.data
            val isAdmin = AppVerificationHelper.isAdminEmail(account?.email)
            appRepository.completeThreeStepHomeTest(
                app = app,
                testerName = account?.displayName?.ifBlank { x.developerFallbackLabel } ?: x.developerFallbackLabel,
                reviewScreenshotHash = progress.verifiedReviewHash
            ).onSuccess { awarded ->
                _homeTestProgress.update { map -> map - app.id }
                _actionMessage.value = when {
                    awarded && isAdmin -> String.format(x.adminVerificationCompleteFormat, app.appName)
                    awarded -> String.format(x.coinsCreditedFormat, app.appName)
                    else -> String.format(x.appAlreadyVerifiedFormat, app.appName)
                }
            }.onFailure { err ->
                val msg = friendlyFirestoreMessage(err, x.unableCompleteVerification)
                _homeTestProgress.update { map ->
                    map + (app.id to (map[app.id] ?: HomeTestProgress()).copy(isSubmitting = false, errorMessage = msg))
                }
                _actionMessage.value = msg
            }
        }
    }

    fun runAppIntegrityAndBlueTickSync(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastSyncAtMillis < 4_000L) return
        lastSyncAtMillis = now

        // Refresh any active 30s step-2 timer using elapsed wall time
        val currentMap = _homeTestProgress.value
        if (currentMap.isNotEmpty()) {
            val updated = currentMap.mapValues { (_, prog) ->
                if (prog.activeSessionStartedAtMillis != null && !prog.step2Completed) {
                    val total = prog.currentSeconds(now)
                    if (total >= AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED) {
                        prog.copy(
                            accumulatedSeconds = total,
                            activeSessionStartedAtMillis = null,
                            step2Completed = true,
                            errorMessage = null
                        )
                    } else {
                        prog
                    }
                } else {
                    prog
                }
            }
            if (updated != currentMap) {
                _homeTestProgress.value = updated
                updated.forEach { (appId, prog) ->
                    if (prog != currentMap[appId]) persistTimerProgress(appId, prog)
                }
            }
        }

        viewModelScope.launch {
            userRepository.ensureAdminUnlimitedCoins()
            appRepository.auditHomeInstallVerifications(context)
                .onSuccess { warningMsg ->
                    if (!warningMsg.isNullOrBlank()) {
                        _actionMessage.value = warningMsg
                    }
                }
            val displayName = (userAccount.value as? UiState.Success)?.data?.displayName?.ifBlank { extras().testerFallbackLabel }
                ?: extras().testerFallbackLabel
            packRepository.syncGroupBlueTicksAndEnforceRules(context, displayName)
                .onSuccess { kickMsg ->
                    if (!kickMsg.isNullOrBlank()) {
                        _actionMessage.value = kickMsg
                    }
                }

            // Throttled 15-day cleanup (max once per 24h) to keep Firestore within Spark Tier free limits
            val lastCleanup = preferences.value.lastCleanupAtMillis
            if (now - lastCleanup >= 86_400_000L) {
                val cutoff15Days = now - 15L * 86_400_000L
                val cutoff30Days = now - 30L * 86_400_000L
                appRepository.cleanupExpiredVerifications(currentUserId, cutoff15Days)
                packRepository.cleanupExpiredPackRecords(currentUserId, cutoff15Days)
                communityRepository.cleanupExpiredChatMessages(currentUserId, cutoff15Days)
                userRepository.cleanupExpiredReadNotifications(currentUserId, cutoff15Days)
                runCatching {
                    localDao?.deleteExpiredNotifications(cutoff30Days)
                    localDao?.deleteExpiredTimers(cutoff15Days)
                }
                preferencesManager.setLastCleanupAtMillis(now)
            }
        }
    }

    suspend fun createTestingPack(app: SubmittedApp, packTitle: String): Result<String> {
        val account = (userAccount.value as? UiState.Success)?.data
        return packRepository.createTestingPack(
            displayName = account?.displayName?.ifBlank { extras().developerFallbackLabel } ?: extras().developerFallbackLabel,
            avatarUrl = account?.avatarUrl ?: "",
            app = app,
            packTitle = packTitle
        )
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            if (id.startsWith("local_")) {
                runCatching { localDao?.markNotificationRead(id) }
            } else {
                userRepository.markNotificationRead(id)
            }
        }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        viewModelScope.launch {
            val localIds = unreadIds.filter { it.startsWith("local_") }
            val cloudIds = unreadIds.filterNot { it.startsWith("local_") }
            if (localIds.isNotEmpty()) {
                runCatching { localDao?.markAllNotificationsRead(currentUserId) }
            }
            if (cloudIds.isNotEmpty()) {
                userRepository.markAllNotificationsRead(cloudIds)
            }
        }
    }

    fun unblockUser(blockedUserId: String) {
        val x = extras()
        viewModelScope.launch {
            communityRepository.unblockUser(blockedUserId)
                .onSuccess { _actionMessage.value = x.userUnblocked }
                .onFailure { _actionMessage.value = friendlyFirestoreMessage(it, x.unableUnblockUser) }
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

    fun setHomeCategoryFilter(category: String) {
        viewModelScope.launch { preferencesManager.setHomeCategoryFilter(category) }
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
