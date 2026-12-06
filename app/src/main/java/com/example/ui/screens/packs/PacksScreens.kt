package com.example.ui.screens.packs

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackMember
import com.example.data.model.PackStatus
import com.example.data.model.TestingPack
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PackStatusChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.components.TestingPackCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnCyanContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch

@Composable
fun PacksScreen(
    currentUserId: String,
    availablePacksState: UiState<List<TestingPack>>,
    myPacksState: UiState<List<TestingPack>>,
    onOpenPackDetails: (String) -> Unit,
    onOpenTestingReport: () -> Unit,
    onOpenQuickApps: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Available Packs", "My Packs")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(
            title = "Testing Packs",
            actions = {
                IconButton(
                    onClick = onOpenTestingReport,
                    modifier = Modifier.testTag("packs_report_button")
                ) {
                    Icon(Icons.Default.Assessment, contentDescription = "Testing Report")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                    modifier = Modifier.testTag("packs_tab_$index")
                )
            }
        }

        val activeState = if (selectedTab == 0) availablePacksState else myPacksState
        when (activeState) {
            is UiState.Loading -> LoadingStateView("Loading Testing Packs...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(activeState.message) }
            is UiState.Success -> {
                val packs = activeState.data
                if (packs.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Groups,
                            title = if (selectedTab == 0) "No Open Testing Packs Yet" else "You Haven't Joined Any Packs",
                            subtitle = if (selectedTab == 0) {
                                "Open a 12-tester, 14-day Testing Pack from any published app's detail page."
                            } else {
                                "Join an available Testing Pack to start collaborating with 12 fellow Android developers."
                            },
                            actionLabel = if (selectedTab == 0) "Browse Quick Apps" else "View Available Packs",
                            onAction = {
                                if (selectedTab == 0) onOpenQuickApps() else selectedTab = 0
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Packs require 12 eligible volunteer testers to activate their 14-day period. Participation does not guarantee Play Store approval.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        items(packs, key = { it.id }) { pack ->
                            TestingPackCard(
                                pack = pack,
                                currentUserId = currentUserId,
                                onOpenPack = { onOpenPackDetails(pack.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PackDetailScreen(
    currentUserId: String,
    userDisplayName: String,
    userAvatarUrl: String,
    packState: UiState<TestingPack?>,
    membersState: UiState<List<PackMember>>,
    checkInsState: UiState<List<DailyCheckIn>>,
    onBackClick: () -> Unit,
    onViewApp: (String) -> Unit,
    onOpenDailyCheckIn: (String, Int) -> Unit,
    onOpenPackChat: (String) -> Unit,
    onOpenMemberProfile: (String) -> Unit,
    onJoinPack: suspend (displayName: String, avatarUrl: String) -> Result<Boolean>,
    onLeavePack: suspend (TestingPack) -> Result<Unit>,
    onCancelPack: suspend () -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var showJoinAgreementDialog by remember { mutableStateOf(false) }
    var agreementChecked by remember { mutableStateOf(false) }
    var actionBusy by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Pack Details", onBackClick = onBackClick)

        when (packState) {
            is UiState.Loading -> LoadingStateView("Loading Testing Pack...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(packState.message) }
            is UiState.Success -> {
                val pack = packState.data
                if (pack == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Groups,
                            title = "Testing Pack Not Found",
                            subtitle = "This pack may have been cancelled or removed."
                        )
                    }
                } else {
                    val isMember = currentUserId in pack.memberUids
                    val isCreator = pack.creatorId == currentUserId
                    val status = PackStatus.fromString(pack.status)
                    val members = (membersState as? UiState.Success)?.data.orEmpty()
                    val userCheckIns = (checkInsState as? UiState.Success)?.data.orEmpty()
                    val timeline = remember(pack, userCheckIns) {
                        DateTimeUtils.build14DayTimeline(pack, userCheckIns)
                    }
                    val currentDay = remember(pack) { DateTimeUtils.computeCurrentPackDay(pack) }
                    val remainingDays = remember(pack) { DateTimeUtils.computeRemainingDays(pack) }
                    val alreadyCheckedInToday = userCheckIns.any { it.dayNumber == currentDay }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (feedbackBanner != null) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = feedbackBanner.orEmpty(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        // Overview Card
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PACK #${pack.id.take(8).uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        PackStatusChip(pack.status)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = pack.title, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        text = "${pack.appName} (${pack.appPackageName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    // 12-Member Progress
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "12-Member Recruitment",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            text = "${pack.joinedCount} / ${pack.targetTesters} joined",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (pack.joinedCount / 12f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Dates & 14-day countdown
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (status == PackStatus.ACTIVE) {
                                                        "Day $currentDay of 14 • $remainingDays days left"
                                                    } else if (status == PackStatus.COMPLETED) {
                                                        "14-Day Cycle Completed"
                                                    } else {
                                                        "Waiting for ${12 - pack.joinedCount} more testers"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = if (pack.startDate != null && pack.endDate != null) {
                                                        "${DateTimeUtils.formatDate(pack.startDate)} → ${DateTimeUtils.formatDate(pack.endDate)}"
                                                    } else {
                                                        "Created ${DateTimeUtils.formatDate(pack.createdAt)}"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusBadge(
                                                label = "${userCheckIns.size}/14 check-ins",
                                                containerColor = CyanContainer,
                                                contentColor = OnCyanContainer
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Primary Actions Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onViewApp(pack.appId) },
                                            modifier = Modifier.weight(1f).testTag("pack_view_app_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("View App")
                                        }
                                        if (isMember) {
                                            OutlinedButton(
                                                onClick = { onOpenPackChat(pack.id) },
                                                modifier = Modifier.weight(1f).testTag("pack_chat_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Chat,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Pack Chat")
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (!isMember && status == PackStatus.WAITING_FOR_MEMBERS && pack.joinedCount < 12) {
                                        Button(
                                            onClick = {
                                                agreementChecked = false
                                                showJoinAgreementDialog = true
                                            },
                                            enabled = !actionBusy,
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_pack_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Join Testing Pack (${12 - pack.joinedCount} spots left)")
                                        }
                                    } else if (isMember && status == PackStatus.ACTIVE) {
                                        Button(
                                            onClick = { onOpenDailyCheckIn(pack.id, currentDay) },
                                            enabled = !alreadyCheckedInToday,
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("daily_checkin_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                if (alreadyCheckedInToday) {
                                                    "Day $currentDay Check-in Completed"
                                                } else {
                                                    "Daily Check-in (Day $currentDay)"
                                                }
                                            )
                                        }
                                    }

                                    if (isMember && !isCreator && status != PackStatus.COMPLETED && status != PackStatus.CANCELLED) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        TextButton(
                                            onClick = {
                                                actionBusy = true
                                                scope.launch {
                                                    val res = onLeavePack(pack)
                                                    actionBusy = false
                                                    res.onSuccess {
                                                        feedbackBanner = "You left this Testing Pack. Pack dates remain unchanged."
                                                    }.onFailure {
                                                        feedbackBanner = friendlyFirestoreMessage(it, "Unable to leave pack.")
                                                    }
                                                }
                                            },
                                            enabled = !actionBusy,
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(
                                                text = if (status == PackStatus.ACTIVE) "Leave Active Pack (-5 Trust)" else "Leave Pack",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else if (isCreator && status == PackStatus.WAITING_FOR_MEMBERS) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        TextButton(
                                            onClick = {
                                                actionBusy = true
                                                scope.launch {
                                                    val res = onCancelPack()
                                                    actionBusy = false
                                                    res.onSuccess {
                                                        feedbackBanner = "Testing Pack cancelled."
                                                    }.onFailure {
                                                        feedbackBanner = friendlyFirestoreMessage(it, "Unable to cancel pack.")
                                                    }
                                                }
                                            },
                                            enabled = !actionBusy,
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Cancel Pack", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        // Pack Members Strip
                        item {
                            Text(
                                text = "Pack Volunteers (${members.size}/12)",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (members.isEmpty()) {
                                Text(
                                    text = "Loading volunteer member roster...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(members, key = { it.id }) { member ->
                                        Card(
                                            modifier = Modifier
                                                .width(126.dp)
                                                .clickable { onOpenMemberProfile(member.userId) },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                UserAvatar(
                                                    displayName = member.displayName,
                                                    avatarUrl = member.avatarUrl,
                                                    size = 42.dp
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = member.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${member.checkInsCompleted}/14 days • ${member.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 14-Day Timeline
                        item {
                            Text(
                                text = "14-Day Testing Timeline",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Server-calculated dates; periods never reset silently.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(timeline, key = { it.dayNumber }) { slot ->
                            val (icon, tint, bg, label) = when (slot.status) {
                                "CHECKED_IN" -> Quad(Icons.Default.CheckCircle, EmeraldSuccess, EmeraldContainer, "Checked In • Feedback Sent")
                                "TODAY" -> Quad(Icons.Default.Schedule, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, "Today • Tap to Check In")
                                "MISSED" -> Quad(Icons.Default.WarningAmber, RoseDanger, RoseContainer, "Missed")
                                else -> Quad(Icons.Default.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant, "Upcoming")
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isMember && status == PackStatus.ACTIVE && slot.status == "TODAY") {
                                        onOpenDailyCheckIn(pack.id, slot.dayNumber)
                                    },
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
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Day ${slot.dayNumber} • ${slot.dateLabel}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tint
                                        )
                                    }
                                    if (slot.checkIn != null) {
                                        StatusBadge(
                                            label = "Feedback Logged",
                                            containerColor = EmeraldContainer,
                                            contentColor = EmeraldSuccess
                                        )
                                    }
                                }
                            }
                        }

                        // Transparency Disclaimer
                        item {
                            Surface(
                                color = AmberContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "Compliance Notice: TestCircle facilitates genuine volunteer testing collaboration. Joining or completing a 14-day pack does not guarantee Google Play production approval.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarning,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (showJoinAgreementDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!actionBusy) showJoinAgreementDialog = false },
                            title = { Text("Volunteer Pack Agreement") },
                            text = {
                                Column {
                                    Text(
                                        text = "• I am participating voluntarily as an eligible community member (18+).\n" +
                                            "• I will test the app honestly and provide constructive usability/bug feedback.\n" +
                                            "• I will never exchange Sparks or participation for positive Play Store ratings or 5-star reviews.\n" +
                                            "• The 14-day period begins only once 12 testers join.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = agreementChecked,
                                            onCheckedChange = { agreementChecked = it },
                                            modifier = Modifier.testTag("pack_agreement_checkbox")
                                        )
                                        Text(
                                            text = "I accept the Volunteer Testing Agreement",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = agreementChecked && !actionBusy,
                                    onClick = {
                                        actionBusy = true
                                        scope.launch {
                                            val result = onJoinPack(userDisplayName, userAvatarUrl)
                                            actionBusy = false
                                            showJoinAgreementDialog = false
                                            result.onSuccess { becameActive ->
                                                feedbackBanner = if (becameActive) {
                                                    "You are the 12th volunteer! The 14-day Testing Pack is now Active."
                                                } else {
                                                    "Joined Testing Pack! You'll be notified once 12 testers are ready."
                                                }
                                            }.onFailure { err ->
                                                feedbackBanner = friendlyFirestoreMessage(err, "Unable to join Testing Pack.")
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("confirm_join_pack_button")
                                ) {
                                    Text(if (actionBusy) "Joining..." else "Join Pack")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showJoinAgreementDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
