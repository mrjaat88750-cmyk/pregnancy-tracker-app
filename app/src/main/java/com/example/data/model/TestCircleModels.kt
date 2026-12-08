package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppCategory(val displayName: String) {
    GAMES("Games"),
    EDUCATION("Education"),
    TOOLS("Tools"),
    PRODUCTIVITY("Productivity"),
    ENTERTAINMENT("Entertainment");

    companion object {
        fun fromString(raw: String): AppCategory =
            entries.firstOrNull { it.displayName.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: TOOLS
    }
}

enum class AppStatus(val label: String) {
    NOT_LISTED("Not Listed"),
    LISTED("Listed"),
    DRAFT("Draft"),
    PUBLISHED("Published");

    fun isListed(): Boolean = this == LISTED || this == PUBLISHED

    companion object {
        fun fromString(raw: String): AppStatus =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: NOT_LISTED
    }
}

enum class ListingPlan(
    val displayName: String,
    val costSparks: Int,
    val maxTesters: Int,
    val durationDays: Int
) {
    FREE("Standard", 220, 12, 14),
    BASIC("Basic", 0, 12, 14),
    PREMIUM("Premium", 0, 20, 30);

    companion object {
        fun fromString(raw: String): ListingPlan =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class PackStatus(val label: String) {
    WAITING_FOR_MEMBERS("Waiting for Members"),
    READY_TO_START("Ready to Start"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(raw: String): PackStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WAITING_FOR_MEMBERS
    }
}

enum class TrustLevel(val label: String, val minScore: Int) {
    NEWCOMER("Newcomer", 0),
    RELIABLE("Reliable Tester", 60),
    TRUSTED("Trusted Builder", 75),
    GUARDIAN("Circle Guardian", 90);

    companion object {
        fun fromScore(score: Int): TrustLevel = when {
            score >= 90 -> GUARDIAN
            score >= 75 -> TRUSTED
            score >= 60 -> RELIABLE
            else -> NEWCOMER
        }

        fun fromString(raw: String): TrustLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEWCOMER
    }
}

enum class NotificationType(val label: String) {
    NEW_PACK("New Group"),
    PACK_MEMBERSHIP("Group Membership"),
    PACK_STARTING("Group Starting"),
    PACK_STARTED("Pack Started!"),
    DAILY_REMINDER("Daily Check-in"),
    NEW_FEEDBACK("New Feedback"),
    PACK_COMPLETED("Group Completed"),
    SECURITY_UPDATE("Account Security"),
    SPARKS_EARNED("Coins Earned"),
    NEW_TESTER("New Tester!"),
    UNINSTALL_WARNING("Uninstall Warning"),
    GROUP_KICK_VIOLATION("Group Rule Alert");

    companion object {
        fun fromString(raw: String): NotificationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW_PACK
    }
}

enum class ReportTargetType(val label: String) {
    APP("App Listing"),
    BROKEN_URL("Broken Play Store URL"),
    CHAT_MESSAGE("Chat Message"),
    USER("Community Member"),
    OTHER("Other Issue")
}

enum class ReportReason(val label: String) {
    SPAM("Spam or self-promotion"),
    BROKEN_LINK("Broken Play Store link"),
    ABUSE("Harassment or abusive conduct"),
    POLICY_VIOLATION("Google Play / Community policy violation"),
    MISLEADING_CLAIMS("Misleading or fake testing claims"),
    OTHER("Other concern")
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val ageConfirmed18Plus: Boolean = false,
    val privacyConsentAccepted: Boolean = false,
    val sparksBalance: Int = 0,
    val trustScore: Int = 50,
    val trustLevel: String = TrustLevel.NEWCOMER.name,
    val packsJoinedCount: Int = 0,
    val completedPacksCount: Int = 0,
    val totalCheckInsCount: Int = 0,
    val fcmToken: String = "",
    val notificationsEnabled: Boolean = true,
    val onboardingComplete: Boolean = false,
    val verifiedCleanDeveloper: Boolean = false,
    val uninstallWarningsCount: Int = 0,
    val earlyUninstallWarningActive: Boolean = false,
    val warningMessage: String = "",
    val warningDeadlineAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val trustScore: Int = 50,
    val trustLevel: String = TrustLevel.NEWCOMER.name,
    val packsJoinedCount: Int = 0,
    val completedPacksCount: Int = 0,
    val verifiedCleanDeveloper: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubmittedApp(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val appName: String = "",
    val developerName: String = "",
    val packageName: String = "",
    val playStoreUrl: String = "",
    val description: String = "",
    val category: String = AppCategory.TOOLS.displayName,
    val testingInstructions: String = "",
    val testingContact: String = "",
    val iconBase64: String = "",
    val iconUrl: String = "",
    val requiresTestLogin: Boolean = false,
    val testLoginEmail: String = "",
    val testLoginPassword: String = "",
    val playConsoleSetupCompleted: Boolean = false,
    val listingPlan: String = "FREE",
    val targetTesters: Int = 12,
    val testedByUids: List<String> = emptyList(),
    val listedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val status: String = AppStatus.NOT_LISTED.name,
    val volunteersCount: Int = 0,
    val testingActivityCount: Int = 0,
    val ownerVerifiedClean: Boolean = false,
    val warningBannerMessage: String = "",
    val warningIssuedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstallVerification(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appName: String = "",
    val packageName: String = "",
    val appOwnerId: String = "",
    val testerUid: String = "",
    val testerName: String = "",
    val source: String = "HOME",
    val packId: String = "",
    val step1Installed: Boolean = false,
    val step2Active40s: Boolean = false,
    val step2Active30s: Boolean = false,
    val step3ReviewConfirmed: Boolean = false,
    val coinsAwarded: Int = 0,
    val status: String = "PENDING",
    val verifiedAt: Timestamp? = null,
    val windowEndsAt: Timestamp? = null,
    val uninstalledDetectedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestingPack(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val appId: String = "",
    val appName: String = "",
    val appCategory: String = AppCategory.TOOLS.displayName,
    val appPackageName: String = "",
    val playStoreUrl: String = "",
    val testingInstructions: String = "",
    val title: String = "",
    val targetTesters: Int = 16,
    val joinedCount: Int = 1,
    val durationDays: Int = 14,
    val entryCostSparks: Int = 80,
    val status: String = PackStatus.WAITING_FOR_MEMBERS.name,
    val memberUids: List<String> = emptyList(),
    val totalCheckIns: Int = 0,
    val testingStartsAt: Timestamp? = null,
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackMember(
    @DocumentId val id: String = "",
    val packId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val appId: String = "",
    val appName: String = "",
    val developerName: String = "",
    val appIconBase64: String = "",
    val appIconUrl: String = "",
    val playStoreUrl: String = "",
    val installedAppIds: List<String> = emptyList(),
    val role: String = "TESTER",
    val status: String = "ACTIVE",
    val checkInsCompleted: Int = 0,
    val agreementAccepted: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyCheckIn(
    @DocumentId val id: String = "",
    val packId: String = "",
    val appId: String = "",
    val userId: String = "",
    val dayNumber: Int = 1,
    val voluntaryParticipationConfirmed: Boolean = false,
    val functionalityNotes: String = "",
    val usabilityFeedback: String = "",
    val bugsEncountered: String = "",
    val suggestions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestingFeedback(
    @DocumentId val id: String = "",
    val packId: String = "",
    val appId: String = "",
    val appOwnerId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val dayNumber: Int = 1,
    val functionalityNotes: String = "",
    val usabilityFeedback: String = "",
    val bugsEncountered: String = "",
    val suggestions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = NotificationType.NEW_PACK.name,
    val title: String = "",
    val body: String = "",
    val relatedId: String = "",
    val sparksAmount: Int = 0,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SparksTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Int = 0,
    val type: String = "EARN",
    val reason: String = "DAILY_CHECKIN",
    val description: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrustHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val delta: Int = 0,
    val newScore: Int = 50,
    val reason: String = "INITIAL_VERIFIED",
    val description: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val packId: String = "",
    val title: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val packId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.OTHER.name,
    val targetId: String = "",
    val reason: String = ReportReason.OTHER.name,
    val details: String = "",
    val status: String = "SUBMITTED_FOR_HUMAN_REVIEW",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedUserName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppStats(
    @DocumentId val id: String = "appStats",
    val totalUsers: Int = 0,
    val totalListedApps: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
