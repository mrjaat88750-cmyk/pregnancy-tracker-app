package com.example.ui.screens.community

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AppNotification
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.NotificationType
import com.example.data.model.PackMember
import com.example.data.model.PublicProfile
import com.example.data.model.SparksTransaction
import com.example.data.model.TrustHistoryEntry
import com.example.data.model.TrustLevel
import com.example.data.model.UserAccount
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.GradientBannerCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedCleanDeveloperBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftCyan
import com.example.ui.viewmodel.UiState
import com.example.util.AppVerificationHelper
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SparksHistoryScreen(
    userAccount: UserAccount,
    sparksState: UiState<List<SparksTransaction>>,
    onBackClick: () -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.sparksBalanceHistoryTitle, onBackClick = onBackClick)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GradientBannerCard(colors = listOf(RoyalBlue, ElectricPurple)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = s.coinsLabel,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.availableSparksLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val isAdmin = AppVerificationHelper.isAdminEmail(userAccount.email)
                    Text(
                        text = s.coinsDisplay(userAccount.sparksBalance, userAccount.email),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isAdmin) {
                            String.format(Locale.getDefault(), s.adminActiveSummaryFormat, userAccount.totalCheckInsCount)
                        } else {
                            String.format(
                                Locale.getDefault(),
                                s.userSparksSummaryFormat,
                                userAccount.totalCheckInsCount,
                                userAccount.completedPacksCount
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = s.aboutSparksTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.aboutSparksBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                Text(s.earnedSparksLedgerTitle, style = MaterialTheme.typography.titleLarge)
            }

            when (sparksState) {
                is UiState.Loading -> item { LoadingStateView(s.loadingSparksLedger) }
                is UiState.Error -> item { ErrorStateView(sparksState.message) }
                is UiState.Success -> {
                    if (sparksState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Bolt,
                                title = s.noSparksTxTitle,
                                subtitle = s.noSparksTxSubtitle
                            )
                        }
                    } else {
                        items(sparksState.data, key = { it.id }) { tx ->
                            val isEarn = tx.type == "EARN" && tx.amount >= 0
                            val badgeBg = if (isEarn) EmeraldContainer else AmberContainer
                            val badgeFg = if (isEarn) EmeraldSuccess else AmberWarning
                            val amountLabel = if (isEarn) "+${tx.amount}" else "${tx.amount}"
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(badgeBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = amountLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = badgeFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${LocalLocalizedExtras.current.txReasonLabel(tx.reason)} • ${DateTimeUtils.formatDateTime(tx.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrustScoreScreen(
    userAccount: UserAccount,
    trustHistoryState: UiState<List<TrustHistoryEntry>>,
    onBackClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val level = TrustLevel.fromString(userAccount.trustLevel)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.trustScoreScreenTitle, onBackClick = onBackClick)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GradientBannerCard(colors = listOf(RoyalBlue, SoftCyan)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.currentTrustScoreLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${userAccount.trustScore} / 100",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = s.trustLevelLabel(level),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (userAccount.trustScore / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            s.packsStatsFormat,
                            userAccount.completedPacksCount,
                            userAccount.packsJoinedCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.scoringRulesTitle, style = MaterialTheme.typography.titleMedium)
                        s.scoringRulesList.forEach { rule ->
                            Text(rule, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Text(s.trustHistoryTitle, style = MaterialTheme.typography.titleLarge)
            }

            when (trustHistoryState) {
                is UiState.Loading -> item { LoadingStateView(s.loadingTrustHistory) }
                is UiState.Error -> item { ErrorStateView(trustHistoryState.message) }
                is UiState.Success -> {
                    if (trustHistoryState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Shield,
                                title = s.noTrustEventsTitle,
                                subtitle = s.noTrustEventsSubtitle
                            )
                        }
                    } else {
                        items(trustHistoryState.data, key = { it.id }) { entry ->
                            val positive = entry.delta >= 0
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(
                                        label = if (entry.delta > 0) "+${entry.delta}" else "${entry.delta}",
                                        containerColor = if (positive) EmeraldContainer else RoseContainer,
                                        contentColor = if (positive) EmeraldSuccess else RoseDanger
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.description, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = String.format(
                                                Locale.getDefault(),
                                                s.scorePrefixFormat,
                                                entry.newScore,
                                                DateTimeUtils.formatDateTime(entry.createdAt)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBackClick: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onNavigateRelated: (NotificationType, String) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var selectedFilterKey by remember { mutableStateOf("All") }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotifPermission = granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val list = (notificationsState as? UiState.Success)?.data.orEmpty()
        val unreadIds = list.filter { !it.readFlag }.map { it.id }

        TestCircleTopBar(
            title = s.notificationsLabel,
            onBackClick = onBackClick,
            actions = {
                if (unreadIds.isNotEmpty()) {
                    TextButton(
                        onClick = { onMarkAllRead(unreadIds) },
                        modifier = Modifier.testTag("mark_all_notifications_read")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.markAllReadBtn)
                    }
                }
            }
        )

        val filterTabs = listOf(
            "All" to s.notifFilterAll,
            "Sparks" to s.notifFilterSparks,
            "Groups" to s.notifFilterGroups
        )
        TabRow(
            selectedTabIndex = filterTabs.indexOfFirst { it.first == selectedFilterKey }.coerceAtLeast(0)
        ) {
            filterTabs.forEach { (key, displayLabel) ->
                val count = when (key) {
                    "Sparks" -> list.count { NotificationType.fromString(it.type) == NotificationType.SPARKS_EARNED }
                    "Groups" -> list.count {
                        NotificationType.fromString(it.type) in setOf(
                            NotificationType.NEW_PACK,
                            NotificationType.PACK_MEMBERSHIP,
                            NotificationType.PACK_STARTING,
                            NotificationType.PACK_STARTED,
                            NotificationType.PACK_COMPLETED,
                            NotificationType.DAILY_REMINDER,
                            NotificationType.NEW_TESTER,
                            NotificationType.GROUP_KICK_VIOLATION
                        )
                    }
                    else -> list.size
                }
                Tab(
                    selected = selectedFilterKey == key,
                    onClick = { selectedFilterKey = key },
                    text = {
                        Text(if (count > 0) "$displayLabel ($count)" else displayLabel)
                    },
                    modifier = Modifier.testTag("notifications_filter_$key")
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            Surface(
                color = AmberContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.enablePushPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    ) {
                        Text(s.allowBtn)
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> LoadingStateView(s.loadingNotifications)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(notificationsState.message) }
            is UiState.Success -> {
                val filteredList = list.filter { notif ->
                    val type = NotificationType.fromString(notif.type)
                    when (selectedFilterKey) {
                        "Sparks" -> type == NotificationType.SPARKS_EARNED
                        "Groups" -> type in setOf(
                            NotificationType.NEW_PACK,
                            NotificationType.PACK_MEMBERSHIP,
                            NotificationType.PACK_STARTING,
                            NotificationType.PACK_STARTED,
                            NotificationType.PACK_COMPLETED,
                            NotificationType.DAILY_REMINDER,
                            NotificationType.NEW_TESTER,
                            NotificationType.GROUP_KICK_VIOLATION
                        )
                        else -> true
                    }
                }

                if (filteredList.isEmpty()) {
                    val activeTabLabel = filterTabs.firstOrNull { it.first == selectedFilterKey }?.second ?: selectedFilterKey
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Notifications,
                            title = s.allCaughtUpTitle,
                            subtitle = if (selectedFilterKey == "All") {
                                s.allCaughtUpAllSubtitle
                            } else {
                                String.format(Locale.getDefault(), s.allCaughtUpFilterFormat, activeTabLabel)
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredList, key = { it.id }) { notif ->
                            val type = NotificationType.fromString(notif.type)
                            val isWarningOrKick = type == NotificationType.UNINSTALL_WARNING ||
                                type == NotificationType.GROUP_KICK_VIOLATION
                            val isSparks = type == NotificationType.SPARKS_EARNED || notif.sparksAmount > 0
                            val isGroupAlert = type in setOf(
                                NotificationType.PACK_STARTED,
                                NotificationType.PACK_STARTING,
                                NotificationType.PACK_COMPLETED
                            )
                            val badgeBg = when {
                                isWarningOrKick -> RoseContainer
                                isSparks -> EmeraldContainer
                                isGroupAlert -> MaterialTheme.colorScheme.primaryContainer
                                type == NotificationType.NEW_TESTER -> AmberContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                            val badgeFg = when {
                                isWarningOrKick -> RoseDanger
                                isSparks -> EmeraldSuccess
                                isGroupAlert -> MaterialTheme.colorScheme.primary
                                type == NotificationType.NEW_TESTER -> AmberWarning
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.readFlag) onMarkRead(notif.id)
                                        onNavigateRelated(type, notif.relatedId)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.readFlag) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                                    }
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusBadge(
                                                label = s.notificationTypeLabel(type),
                                                containerColor = badgeBg,
                                                contentColor = badgeFg
                                            )
                                            if (notif.sparksAmount > 0) {
                                                StatusBadge(
                                                    label = "+${notif.sparksAmount} ⚡",
                                                    containerColor = EmeraldContainer,
                                                    contentColor = EmeraldSuccess
                                                )
                                            }
                                        }
                                        Text(
                                            text = DateTimeUtils.formatDateTime(notif.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = notif.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PackChatScreen(
    packId: String,
    currentUserId: String,
    currentUserName: String,
    chatRoomState: UiState<ChatRoom?>,
    messagesState: UiState<List<ChatMessage>>,
    membersState: UiState<List<PackMember>>,
    blockedUsersState: UiState<List<BlockedUser>>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onBackClick: () -> Unit,
    onSendMessage: suspend (senderName: String, text: String, memberUids: List<String>) -> Result<Unit>,
    onBlockUser: suspend (userId: String, userName: String) -> Result<Unit>,
    onReportMessage: (String) -> Unit,
    onOpenMemberProfile: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val scope = rememberCoroutineScope()
    var messageInput by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var selectedMessageForAction by remember { mutableStateOf<ChatMessage?>(null) }

    val blockedIds = (blockedUsersState as? UiState.Success)?.data?.map { it.blockedUserId }?.toSet() ?: emptySet()
    val room = (chatRoomState as? UiState.Success)?.data
    val members = (membersState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TestCircleTopBar(
            title = room?.title ?: s.packGroupChatTitle,
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = { showMembersDialog = true }) {
                    Icon(
                        Icons.Default.Groups,
                        contentDescription = String.format(Locale.getDefault(), s.packMembersCountFormat, members.size)
                    )
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
                        contentDescription = if (isMuted) extras.unmuteChatDesc else extras.muteChatDesc
                    )
                }
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isMuted) s.chatMutedNotice else s.chatRulesNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> LoadingStateView(s.loadingMessages)
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(messagesState.message) }
                is UiState.Success -> {
                    val visibleMessages = messagesState.data.filterNot { it.senderId in blockedIds }
                    if (visibleMessages.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.Groups,
                                title = s.startConversationTitle,
                                subtitle = s.startConversationSubtitle
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleMessages, key = { it.id }) { msg ->
                                val isSystemAlert = msg.senderName == "System Alert" || msg.text.startsWith("🚨")
                                val isMe = msg.senderId == currentUserId && !isSystemAlert
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = when {
                                        isSystemAlert -> Arrangement.Center
                                        isMe -> Arrangement.End
                                        else -> Arrangement.Start
                                    }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            isSystemAlert -> RoseContainer
                                            isMe -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = when {
                                            isSystemAlert -> BorderStroke(1.dp, RoseDanger)
                                            isMe -> null
                                            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        },
                                        modifier = if (isSystemAlert) Modifier.fillMaxWidth() else Modifier.width(290.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = when {
                                                        isSystemAlert -> s.systemAlertLabel
                                                        isMe -> s.youLabel
                                                        else -> msg.senderName
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        isSystemAlert -> RoseDanger
                                                        isMe -> MaterialTheme.colorScheme.onPrimary
                                                        else -> MaterialTheme.colorScheme.primary
                                                    },
                                                    modifier = Modifier.clickable(enabled = !isMe && !isSystemAlert) {
                                                        onOpenMemberProfile(msg.senderId)
                                                    }
                                                )
                                                if (!isMe && !isSystemAlert) {
                                                    Box {
                                                        IconButton(
                                                            onClick = { selectedMessageForAction = msg },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.MoreVert,
                                                                contentDescription = s.reportMessageBtn,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = selectedMessageForAction?.id == msg.id,
                                                            onDismissRequest = { selectedMessageForAction = null }
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text(s.reportMessageBtn) },
                                                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                                                onClick = {
                                                                    selectedMessageForAction = null
                                                                    onReportMessage(msg.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text(String.format(Locale.getDefault(), s.blockUserFormat, msg.senderName)) },
                                                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                                                onClick = {
                                                                    selectedMessageForAction = null
                                                                    scope.launch {
                                                                        onBlockUser(msg.senderId, msg.senderName)
                                                                    }
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = when {
                                                    isSystemAlert -> RoseDanger
                                                    isMe -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSystemAlert) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = DateTimeUtils.formatTime(msg.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMe) {
                                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (chatError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = chatError.orEmpty(),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { if (it.length <= 500) messageInput = it },
                    placeholder = { Text(s.shareNotesHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val memberUids = room?.memberUids ?: listOf(currentUserId)
                        chatError = null
                        sending = true
                        scope.launch {
                            val res = onSendMessage(currentUserName, messageInput, memberUids)
                            sending = false
                            res.onSuccess { messageInput = "" }
                                .onFailure { err ->
                                    chatError = friendlyFirestoreMessage(err, extras.unableSendMessageMsg)
                                }
                        }
                    },
                    enabled = !sending && messageInput.isNotBlank(),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = extras.sendMessageDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showMembersDialog) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text(String.format(Locale.getDefault(), s.packMembersCountFormat, members.size)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(members, key = { it.id }) { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showMembersDialog = false
                                    onOpenMemberProfile(m.userId)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(displayName = m.displayName, avatarUrl = m.avatarUrl, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                                val extra = when {
                                    m.status == "KICKED" || m.status == "REMOVED" -> " • ${s.removedBadge}"
                                    m.installedAppIds.isNotEmpty() -> " • ✓ " + String.format(
                                        Locale.getDefault(),
                                        s.installedCountShortFormat,
                                        m.installedAppIds.size
                                    )
                                    else -> ""
                                }
                                Text(
                                    String.format(Locale.getDefault(), s.memberCheckinsFormat, m.role, m.checkInsCompleted, extra),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) { Text(s.close) }
            }
        )
    }
}

@Composable
fun MemberProfileScreen(
    currentUserId: String,
    profileState: UiState<PublicProfile?>,
    onBackClick: () -> Unit,
    onBlockMember: suspend (String) -> Result<Unit>,
    onReportMember: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val scope = rememberCoroutineScope()
    var banner by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.communityMemberTitle, onBackClick = onBackClick)

        when (profileState) {
            is UiState.Loading -> LoadingStateView(s.loadingMemberProfile)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(profileState.message) }
            is UiState.Success -> {
                val profile = profileState.data
                if (profile == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Person,
                            title = s.profileUnavailableTitle,
                            subtitle = s.profileUnavailableSubtitle
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                UserAvatar(
                                    displayName = profile.displayName,
                                    avatarUrl = profile.avatarUrl,
                                    size = 76.dp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(
                                    label = "${s.trustLevelLabel(TrustLevel.fromString(profile.trustLevel))} • ${profile.trustScore}/100",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                                if (profile.verifiedCleanDeveloper) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    VerifiedCleanDeveloperBadge()
                                }
                                if (profile.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = profile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${profile.packsJoinedCount}", style = MaterialTheme.typography.titleLarge)
                                        Text(s.packsJoinedLabel, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${profile.completedPacksCount}", style = MaterialTheme.typography.titleLarge)
                                        Text(s.completedShortLabel, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (banner != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = banner.orEmpty(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (profile.userId != currentUserId) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onReportMember(profile.userId) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.reportUserBtn)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            onBlockMember(profile.displayName)
                                                .onSuccess {
                                                    banner = String.format(Locale.getDefault(), s.userBlockedFormat, profile.displayName)
                                                }
                                                .onFailure {
                                                    banner = friendlyFirestoreMessage(it, extras.unableBlockUserMsg)
                                                }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.blockUserBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
