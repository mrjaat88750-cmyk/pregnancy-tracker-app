package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferences
import com.example.data.local.db.TestCircleDao
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackMember
import com.example.data.model.PublicProfile
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.repository.AppRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.PackRepository
import com.example.data.repository.UserRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

class AppDetailViewModel(
    private val appId: String,
    private val appRepository: AppRepository
) : ViewModel() {
    val app: StateFlow<UiState<SubmittedApp?>> =
        appRepository.observeApp(appId)
            .asUiStateFlow(viewModelScope, "AppDetailVM", "Failed to load app details")

    val feedback: StateFlow<UiState<List<TestingFeedback>>> =
        appRepository.observeAppFeedback(appId)
            .asUiStateFlow(viewModelScope, "AppDetailVM", "Failed to load testing feedback")
}

class PackDetailViewModel(
    private val packId: String,
    private val currentUserId: String,
    private val packRepository: PackRepository,
    private val localDao: TestCircleDao? = null
) : ViewModel() {
    val pack: StateFlow<UiState<TestingPack?>> =
        packRepository.observePack(packId)
            .asUiStateFlow(viewModelScope, "PackDetailVM", "Failed to load Testing Pack")

    val members: StateFlow<UiState<List<PackMember>>> =
        packRepository.observePackMembers(packId)
            .asUiStateFlow(viewModelScope, "PackDetailVM", "Failed to load pack members")

    val userCheckIns: StateFlow<UiState<List<DailyCheckIn>>> = run {
        val cloudFlow = packRepository.observeUserPackCheckIns(packId, currentUserId)
        val localFlow = localDao?.observeCheckInsForPack(currentUserId, packId)
        if (localFlow != null) {
            combine(cloudFlow, localFlow) { cloudList, localList ->
                val mappedLocal = localList.map { entity ->
                    DailyCheckIn(
                        id = entity.id,
                        packId = entity.packId,
                        appId = entity.appId,
                        userId = entity.userId,
                        dayNumber = entity.dayNumber,
                        voluntaryParticipationConfirmed = true,
                        functionalityNotes = entity.functionalityNotes,
                        usabilityFeedback = entity.usabilityFeedback,
                        bugsEncountered = entity.bugsEncountered,
                        suggestions = entity.suggestions,
                        createdAt = Timestamp(Date(entity.createdAtMillis))
                    )
                }
                (cloudList + mappedLocal)
                    .distinctBy { it.dayNumber }
                    .sortedBy { it.dayNumber }
            }
        } else {
            cloudFlow
        }
    }.asUiStateFlow(viewModelScope, "PackDetailVM", "Failed to load check-in timeline")

    suspend fun joinPack(displayName: String, avatarUrl: String): Result<Boolean> =
        packRepository.joinTestingPack(packId, displayName, avatarUrl)

    suspend fun leavePack(pack: TestingPack): Result<Unit> =
        packRepository.leaveTestingPack(pack)

    suspend fun cancelPack(): Result<Unit> =
        packRepository.cancelWaitingPack(packId)

    suspend fun submitCheckIn(
        pack: TestingPack,
        appOwnerId: String,
        authorName: String,
        dayNumber: Int,
        voluntaryConfirmed: Boolean,
        functionalityNotes: String,
        usabilityFeedback: String,
        bugsEncountered: String,
        suggestions: String
    ): Result<Int> = packRepository.submitDailyCheckIn(
        pack = pack,
        appOwnerId = appOwnerId,
        authorName = authorName,
        dayNumber = dayNumber,
        voluntaryConfirmed = voluntaryConfirmed,
        functionalityNotes = functionalityNotes,
        usabilityFeedback = usabilityFeedback,
        bugsEncountered = bugsEncountered,
        suggestions = suggestions
    )
}

class ChatViewModel(
    private val packId: String,
    private val currentUserId: String,
    private val communityRepository: CommunityRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {
    val chatRoom: StateFlow<UiState<ChatRoom?>> =
        communityRepository.observeChatRoom(packId)
            .asUiStateFlow(viewModelScope, "ChatVM", "Failed to load pack chat room")

    val messages: StateFlow<UiState<List<ChatMessage>>> =
        communityRepository.observeChatMessages(packId, currentUserId)
            .asUiStateFlow(viewModelScope, "ChatVM", "Failed to load chat messages")

    val preferences: StateFlow<UserPreferences> =
        preferencesManager.preferencesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    suspend fun sendMessage(
        senderName: String,
        text: String,
        memberUids: List<String>
    ): Result<Unit> = communityRepository.sendChatMessage(
        roomId = packId,
        packId = packId,
        senderName = senderName,
        text = text,
        memberUids = memberUids
    )

    suspend fun blockUser(blockedUserId: String, blockedUserName: String): Result<Unit> =
        communityRepository.blockUser(blockedUserId, blockedUserName, "Blocked from pack chat")

    fun toggleMuteRoom() {
        viewModelScope.launch { preferencesManager.toggleRoomMuted(packId) }
    }
}

class MemberProfileViewModel(
    private val memberId: String,
    private val userRepository: UserRepository,
    private val communityRepository: CommunityRepository
) : ViewModel() {
    val profile: StateFlow<UiState<PublicProfile?>> =
        userRepository.observePublicProfile(memberId)
            .asUiStateFlow(viewModelScope, "MemberProfileVM", "Failed to load member profile")

    suspend fun blockMember(displayName: String): Result<Unit> =
        communityRepository.blockUser(memberId, displayName, "Blocked from member profile")
}
