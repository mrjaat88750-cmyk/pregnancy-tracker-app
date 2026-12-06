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
import com.example.data.model.ReportTargetType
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
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch

@Composable
fun SparksHistoryScreen(
    userAccount: UserAccount,
    sparksState: UiState<List<SparksTransaction>>,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Sparks Balance & History", onBackClick = onBackClick)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GradientBannerCard(colors = listOf(RoyalBlue, ElectricPurple)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = "Sparks",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Available Sparks",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${userAccount.sparksBalance} Sparks",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${userAccount.totalCheckInsCount} daily check-ins • ${userAccount.completedPacksCount} packs completed",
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
                            text = "About Sparks",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Sparks are virtual community recognition points only.\n" +
                                "• They have zero cash value and cannot be withdrawn, sold, or transferred.\n" +
                                "• Sparks are earned solely for daily testing participation and constructive feedback — never for positive Play Store reviews or 5-star ratings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                Text("Earned Sparks Ledger", style = MaterialTheme.typography.titleLarge)
            }

            when (sparksState) {
                is UiState.Loading -> item { LoadingStateView("Loading Sparks ledger...") }
                is UiState.Error -> item { ErrorStateView(sparksState.message) }
                is UiState.Success -> {
                    if (sparksState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Bolt,
                                title = "No Sparks Transactions Yet",
                                subtitle = "Complete daily check-ins in an active Testing Pack to earn virtual Sparks."
                            )
                        }
                    } else {
                        items(sparksState.data, key = { it.id }) { tx ->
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
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+${tx.amount}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${tx.reason.replace('_', ' ')} • ${DateTimeUtils.formatDateTime(tx.createdAt)}",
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
    val level = TrustLevel.fromString(userAccount.trustLevel)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Trust Score & Reliability", onBackClick = onBackClick)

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
                                text = "Current Trust Score",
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
                                text = level.label,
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
                        text = "${userAccount.completedPacksCount} completed packs • ${userAccount.packsJoinedCount} packs joined",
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
                        Text("Transparent Scoring Rules", style = MaterialTheme.typography.titleMedium)
                        Text("• Verified Google Sign-In starts at 50 (Newcomer).", style = MaterialTheme.typography.bodySmall)
                        Text("• Verified Daily Check-in: +2 Trust Score (capped once per day per pack).", style = MaterialTheme.typography.bodySmall)
                        Text("• Completing a full 14-day Testing Pack: +5 bonus Trust Score.", style = MaterialTheme.typography.bodySmall)
                        Text("• Leaving an active pack early: -5 Trust Score.", style = MaterialTheme.typography.bodySmall)
                        Text("• Levels: Reliable (60+), Trusted (75+), Circle Guardian (90+).", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Text("Trust History", style = MaterialTheme.typography.titleLarge)
            }

            when (trustHistoryState) {
                is UiState.Loading -> item { LoadingStateView("Loading Trust Score history...") }
                is UiState.Error -> item { ErrorStateView(trustHistoryState.message) }
                is UiState.Success -> {
                    if (trustHistoryState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Shield,
                                title = "No Trust Events Yet",
                                subtitle = "Your verified participation milestones will appear here."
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
                                            text = "Score: ${entry.newScore} • ${DateTimeUtils.formatDateTime(entry.createdAt)}",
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
    val context = LocalContext.current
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
            title = "Notifications",
            onBackClick = onBackClick,
            actions = {
                if (unreadIds.isNotEmpty()) {
                    IconButton(
                        onClick = { onMarkAllRead(unreadIds) },
                        modifier = Modifier.testTag("mark_all_notifications_read")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = "Mark all read")
                    }
                }
            }
        )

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
                        text = "Enable push notifications for daily check-in reminders and pack updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    ) {
                        Text("Allow")
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> LoadingStateView("Loading notifications...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(notificationsState.message) }
            is UiState.Success -> {
                if (list.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Notifications,
                            title = "All Caught Up",
                            subtitle = "Pack updates, feedback alerts, and daily testing reminders will appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { notif ->
                            val type = NotificationType.fromString(notif.type)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.readFlag) onMarkRead(notif.id)
                                        if (notif.relatedId.isNotBlank()) {
                                            onNavigateRelated(type, notif.relatedId)
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.readFlag) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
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
                                        StatusBadge(
                                            label = type.label,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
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
            title = room?.title ?: "Pack Group Chat",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = { showMembersDialog = true }) {
                    Icon(Icons.Default.Groups, contentDescription = "Pack Members")
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
                        contentDescription = if (isMuted) "Unmute chat" else "Mute chat"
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
                    text = if (isMuted) "Conversation muted • Text-only pack chat (no files/APKs)."
                    else "Text-only pack chat • No images, files, or public contact sharing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> LoadingStateView("Loading messages...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(messagesState.message) }
                is UiState.Success -> {
                    val visibleMessages = messagesState.data.filterNot { it.senderId in blockedIds }
                    if (visibleMessages.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.Groups,
                                title = "Start the Conversation",
                                subtitle = "Coordinate testing notes and share constructive app feedback with your pack."
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleMessages, key = { it.id }) { msg ->
                                val isMe = msg.senderId == currentUserId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = if (isMe) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.width(290.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isMe) "You" else msg.senderName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.clickable(enabled = !isMe) {
                                                        onOpenMemberProfile(msg.senderId)
                                                    }
                                                )
                                                if (!isMe) {
                                                    Box {
                                                        IconButton(
                                                            onClick = { selectedMessageForAction = msg },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.MoreVert,
                                                                contentDescription = "Message options",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = selectedMessageForAction?.id == msg.id,
                                                            onDismissRequest = { selectedMessageForAction = null }
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text("Report Message") },
                                                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                                                onClick = {
                                                                    selectedMessageForAction = null
                                                                    onReportMessage(msg.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Block ${msg.senderName}") },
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
                                                color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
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
                    placeholder = { Text("Share testing notes...") },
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
                                    chatError = friendlyFirestoreMessage(err, "Unable to send message.")
                                }
                        }
                    },
                    enabled = !sending && messageInput.isNotBlank(),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showMembersDialog) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text("Pack Members (${members.size})") },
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
                                Text("${m.role} • ${m.checkInsCompleted}/14 check-ins", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) { Text("Close") }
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
    val scope = rememberCoroutineScope()
    var banner by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Community Member", onBackClick = onBackClick)

        when (profileState) {
            is UiState.Loading -> LoadingStateView("Loading member profile...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(profileState.message) }
            is UiState.Success -> {
                val profile = profileState.data
                if (profile == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Person,
                            title = "Profile Unavailable",
                            subtitle = "This member profile could not be found."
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
                                    label = "${TrustLevel.fromString(profile.trustLevel).label} • ${profile.trustScore}/100",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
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
                                        Text("Packs Joined", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${profile.completedPacksCount}", style = MaterialTheme.typography.titleLarge)
                                        Text("Completed", style = MaterialTheme.typography.bodySmall)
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
                                    Text("Report User")
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            onBlockMember(profile.displayName)
                                                .onSuccess { banner = "${profile.displayName} has been blocked." }
                                                .onFailure { banner = friendlyFirestoreMessage(it, "Unable to block user.") }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Block User")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
