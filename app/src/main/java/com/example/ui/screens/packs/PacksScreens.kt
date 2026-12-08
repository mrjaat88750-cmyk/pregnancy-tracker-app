package com.example.ui.screens.packs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppStatus
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackMember
import com.example.data.model.PackStatus
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingPack
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PackStatusChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnCyanContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoyalBlue
import com.example.ui.viewmodel.UiState
import com.example.util.AppVerificationHelper
import com.example.util.DateTimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun PacksScreen(
    currentUserId: String,
    userSparksBalance: Int,
    userEmail: String = "",
    availablePacksState: UiState<List<TestingPack>>,
    myPacksState: UiState<List<TestingPack>>,
    myAppsState: UiState<List<SubmittedApp>>,
    allPackMembersState: UiState<List<PackMember>>,
    hasUnreadGroupNotifications: Boolean,
    onOpenPackDetails: (String) -> Unit,
    onOpenTestingReport: () -> Unit,
    onOpenAddApp: () -> Unit,
    onJoinQueueWithApp: suspend (SubmittedApp) -> Result<String>
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAppPickerDialog by remember { mutableStateOf(false) }
    var selectedAppId by remember { mutableStateOf<String?>(null) }
    var joiningQueue by remember { mutableStateOf(false) }
    var queueError by remember { mutableStateOf<String?>(null) }

    val allMembers = (allPackMembersState as? UiState.Success)?.data.orEmpty()
    val myPublishedApps = (myAppsState as? UiState.Success)?.data
        ?.filter { it.status != AppStatus.DRAFT.name }
        .orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.groupsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = s.groupsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenTestingReport,
                modifier = Modifier.testTag("packs_report_button")
            ) {
                Icon(Icons.Default.Assessment, contentDescription = s.testingReportTitle)
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(s.joinGroupTab, s.myGroupsTab).forEachIndexed { index, label ->
                    val isSelected = selectedTab == index
                    Surface(
                        onClick = { selectedTab = index },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (isSelected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("packs_tab_$index")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (index == 1 && hasUnreadGroupNotifications) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(RoseDanger)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (selectedTab == 0) {
            when (availablePacksState) {
                is UiState.Loading -> LoadingStateView(s.loadingQueue)
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(availablePacksState.message) }
                is UiState.Success -> {
                    val formingPack = availablePacksState.data
                        .filter {
                            it.status == PackStatus.WAITING_FOR_MEMBERS.name &&
                                it.joinedCount < it.targetTesters
                        }
                        .minByOrNull { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    val formingMembers = if (formingPack != null) {
                        allMembers.filter { it.packId == formingPack.id }
                    } else {
                        emptyList()
                    }
                    val targetTesters = formingPack?.targetTesters ?: 16
                    val joinedCount = formingPack?.joinedCount ?: 0
                    val spotsLeft = (targetTesters - joinedCount).coerceAtLeast(0)
                    val entryCost = formingPack?.entryCostSparks ?: 80
                    val alreadyInForming = formingPack != null && currentUserId in formingPack.memberUids

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = s.yourGroupAwaits,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (joinedCount == 0) {
                                            String.format(Locale.getDefault(), s.firstToJoinFormat, targetTesters)
                                        } else {
                                            String.format(Locale.getDefault(), s.joinedSpotsFormat, joinedCount, targetTesters, spotsLeft)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldSuccess)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = s.nextGroupForming,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmeraldSuccess
                                            )
                                        }
                                        StatusBadge(
                                            label = if (AppVerificationHelper.isAdminEmail(userEmail)) s.adminFreeBadge else "$entryCost ⚡",
                                            containerColor = AmberContainer,
                                            contentColor = AmberWarning
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    GroupFourByFourSpotGrid(
                                        members = formingMembers,
                                        totalSpots = targetTesters
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = s.autoPlacedNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = AmberWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(
                                                Locale.getDefault(),
                                                s.yourBalanceFormat,
                                                s.coinsDisplay(userSparksBalance, userEmail)
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    if (alreadyInForming && formingPack != null) {
                                        Button(
                                            onClick = { onOpenPackDetails(formingPack.id) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("view_forming_group_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                String.format(
                                                    Locale.getDefault(),
                                                    s.viewFormingGroupFormat,
                                                    joinedCount,
                                                    targetTesters
                                                )
                                            )
                                        }
                                    } else {
                                        val btnLabel = if (AppVerificationHelper.isAdminEmail(userEmail)) {
                                            s.joinGroupAdminFree
                                        } else {
                                            String.format(Locale.getDefault(), s.joinGroupCostFormat, entryCost)
                                        }
                                        Button(
                                            onClick = {
                                                queueError = null
                                                selectedAppId = myPublishedApps.firstOrNull()?.id
                                                showAppPickerDialog = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("join_queue_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(btnLabel)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = s.howGroupsWorkTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    GroupRuleStepRow("1", s.groupStep1)
                                    GroupRuleStepRow("2", s.groupStep2)
                                    GroupRuleStepRow("3", s.groupStep3)
                                    GroupRuleStepRow("4", s.groupStep4)
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = s.groupRulesTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    GroupRuleMetricRow(s.joinCostLabel, "80 ⚡", AmberWarning)
                                    GroupRuleMetricRow(s.groupCompleteLabel, "+100 ⚡", EmeraldSuccess)
                                    GroupRuleMetricRow(s.dayMissedLabel, "-20 ⚡", RoseDanger)
                                    GroupRuleMetricRow(s.leftEarlyLabel, "-100 ⚡", RoseDanger)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (myPacksState) {
                is UiState.Loading -> LoadingStateView(s.loadingYourGroups)
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(myPacksState.message) }
                is UiState.Success -> {
                    val myPacks = myPacksState.data
                    if (myPacks.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.Groups,
                                title = s.noActiveGroupsTitle,
                                subtitle = s.noActiveGroupsSubtitle,
                                actionLabel = s.joinAGroupBtn,
                                onAction = { selectedTab = 0 }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(myPacks, key = { it.id }) { pack ->
                                val packMembers = allMembers.filter { it.packId == pack.id }
                                MyGroupCard(
                                    pack = pack,
                                    members = packMembers,
                                    onViewGroup = { onOpenPackDetails(pack.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppPickerDialog) {
        AlertDialog(
            onDismissRequest = { if (!joiningQueue) showAppPickerDialog = false },
            title = { Text(s.selectYourAppTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (myPublishedApps.isEmpty()) {
                        Text(
                            text = s.addAppBeforeGroupMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (AppVerificationHelper.isAdminEmail(userEmail)) {
                                s.groupPickerAdminDesc
                            } else {
                                s.groupPickerCostDesc
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        myPublishedApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedAppId = app.id }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedAppId == app.id,
                                    onClick = { selectedAppId = app.id }
                                )
                                AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, iconUrl = app.iconUrl, size = 36.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.developerName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (queueError != null) {
                        Text(
                            text = queueError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                if (myPublishedApps.isEmpty()) {
                    Button(
                        onClick = {
                            showAppPickerDialog = false
                            onOpenAddApp()
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.addAppBtn)
                    }
                } else {
                    val chosen = myPublishedApps.firstOrNull { it.id == selectedAppId }
                    Button(
                        enabled = !joiningQueue && chosen != null,
                        onClick = {
                            if (chosen != null) {
                                joiningQueue = true
                                queueError = null
                                scope.launch {
                                    val res = onJoinQueueWithApp(chosen)
                                    joiningQueue = false
                                    res.onSuccess { packId ->
                                        showAppPickerDialog = false
                                        onOpenPackDetails(packId)
                                    }.onFailure { err ->
                                        queueError = friendlyFirestoreMessage(err, s.errorGeneric)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("confirm_join_queue_button")
                    ) {
                        if (joiningQueue) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (AppVerificationHelper.isAdminEmail(userEmail)) s.joinAdminFreeShort else s.joinCostShort)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !joiningQueue,
                    onClick = { showAppPickerDialog = false }
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun GroupFourByFourSpotGrid(
    members: List<PackMember>,
    totalSpots: Int = 16
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (rowIdx in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIdx in 0 until 4) {
                    val spotIndex = rowIdx * 4 + colIdx
                    val member = members.getOrNull(spotIndex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (member != null) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (member != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (spotIndex >= totalSpots) {
                            Spacer(modifier = Modifier.size(1.dp))
                        } else if (member != null) {
                            AppIconAvatar(
                                appName = member.appName.ifBlank { member.displayName },
                                iconBase64 = member.appIconBase64,
                                iconUrl = member.appIconUrl,
                                size = 46.dp,
                                cornerRadius = 12.dp
                            )
                        } else {
                            Text(
                                text = "${spotIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyGroupCard(
    pack: TestingPack,
    members: List<PackMember>,
    onViewGroup: () -> Unit
) {
    val s = LocalAppStrings.current
    val status = PackStatus.fromString(pack.status)
    val isSetupPhase = status == PackStatus.ACTIVE &&
        (pack.testingStartsAt?.toDate()?.time ?: 0L) > System.currentTimeMillis()
    val (dotColor, statusText) = when {
        status == PackStatus.COMPLETED -> MaterialTheme.colorScheme.primary to String.format(
            Locale.getDefault(),
            s.groupCompletedFormat,
            pack.durationDays
        )
        status == PackStatus.CANCELLED -> RoseDanger to s.groupCancelledStatus
        isSetupPhase -> AmberWarning to s.groupSetupPhaseStatus
        status == PackStatus.ACTIVE -> EmeraldSuccess to s.groupActiveStatus
        else -> AmberWarning to s.groupFormingStatus
    }
    val progress = (pack.joinedCount.toFloat() / pack.targetTesters.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onViewGroup() }
            .testTag("my_group_card_${pack.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.getDefault(), s.packIdFormat, pack.id.take(8).uppercase()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        label = String.format(Locale.getDefault(), s.devsCountFormat, pack.joinedCount, pack.targetTesters),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    StatusBadge(
                        label = String.format(Locale.getDefault(), s.daysCountFormat, pack.durationDays),
                        containerColor = CyanContainer,
                        contentColor = OnCyanContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = dotColor,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(modifier = Modifier.height(14.dp))
            GroupFourByFourSpotGrid(members = members, totalSpots = pack.targetTesters)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onViewGroup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("view_group_button_${pack.id}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.viewGroupBtn)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showJoinAgreementDialog by remember { mutableStateOf(false) }
    var showDailyAppsSheet by remember { mutableStateOf(false) }
    var showLeaveConfirmDialog by remember { mutableStateOf(false) }
    var agreementChecked by remember { mutableStateOf(false) }
    var actionBusy by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val loadedPack = (packState as? UiState.Success)?.data
        val topTitle = if (loadedPack != null) {
            String.format(Locale.getDefault(), s.packIdFormat, loadedPack.id.take(8).uppercase())
        } else {
            s.groupDetailsTitle
        }
        TestCircleTopBar(title = topTitle, onBackClick = onBackClick)

        when (packState) {
            is UiState.Loading -> LoadingStateView(s.loadingGroupDetails)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(packState.message) }
            is UiState.Success -> {
                val pack = packState.data
                if (pack == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Groups,
                            title = s.groupNotFoundTitle,
                            subtitle = s.groupNotFoundSubtitle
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
                    val alreadyCheckedInToday = userCheckIns.any { it.dayNumber == currentDay }

                    val myMember = members.firstOrNull { it.userId == currentUserId }
                    val myInstalledIds = myMember?.installedAppIds?.toSet() ?: emptySet()
                    val activePeerMembers = members.filter { it.userId != currentUserId && it.status == "ACTIVE" && it.appId.isNotBlank() }
                    val otherMemberApps = activePeerMembers
                    val installedCount = otherMemberApps.count { it.appId in myInstalledIds }
                    val targetTesters = pack.targetTesters.coerceAtLeast(1)
                    val countdownHms = DateTimeUtils.formatCountdownHms(pack.testingStartsAt, nowMillis)
                    val isBeforeTestingStart = (pack.testingStartsAt?.toDate()?.time ?: 0L) > nowMillis
                    val todayEndsHms = remember(nowMillis) {
                        val cal = java.util.Calendar.getInstance()
                        cal.timeInMillis = nowMillis
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 23)
                        cal.set(java.util.Calendar.MINUTE, 59)
                        cal.set(java.util.Calendar.SECOND, 59)
                        val rem = (cal.timeInMillis - nowMillis).coerceAtLeast(0L)
                        val h = rem / 3_600_000L
                        val m = (rem % 3_600_000L) / 60_000L
                        val sec = (rem % 60_000L) / 1000L
                        "%02d:%02d:%02d".format(h, m, sec)
                    }
                    val myAppOpenedTodayCount = if (myMember?.appId?.isNotBlank() == true) {
                        members.count { other ->
                            other.userId != currentUserId && other.status == "ACTIVE" && myMember.appId in other.installedAppIds
                        }
                    } else 0
                    val daysDoneCount = myMember?.checkInsCompleted ?: userCheckIns.size
                    val missedDaysCount = if (status == PackStatus.ACTIVE) {
                        ((currentDay - 1) - daysDoneCount).coerceAtLeast(0)
                    } else 0

                    LazyColumn(
                        state = listState,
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = String.format(Locale.getDefault(), s.packIdFormat, pack.id.take(8).uppercase()),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = String.format(Locale.getDefault(), s.mutualGroupSubtitleFormat, pack.durationDays),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        PackStatusChip(pack.status)
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatBox(
                                            value = "${pack.joinedCount}/$targetTesters",
                                            label = s.devsLabel,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatBox(
                                            value = String.format(Locale.getDefault(), s.daysCountFormat, pack.durationDays),
                                            label = s.durationLabel,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatBox(
                                            value = "${pack.entryCostSparks} ⚡",
                                            label = s.toJoinLabel,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { (pack.joinedCount.toFloat() / targetTesters.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showDailyAppsSheet = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pack_open_daily_apps_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(s.openBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (isMember) {
                                            OutlinedButton(
                                                onClick = { onOpenPackChat(pack.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("pack_chat_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Chat,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(s.groupChatBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }

                                    if (!isMember && status == PackStatus.WAITING_FOR_MEMBERS && pack.joinedCount < targetTesters) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                agreementChecked = false
                                                showJoinAgreementDialog = true
                                            },
                                            enabled = !actionBusy,
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_pack_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                String.format(
                                                    Locale.getDefault(),
                                                    s.joinGroupSpotsLeftFormat,
                                                    targetTesters - pack.joinedCount
                                                )
                                            )
                                        }
                                    } else if (isMember && status == PackStatus.ACTIVE) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { onOpenDailyCheckIn(pack.id, currentDay) },
                                            enabled = !alreadyCheckedInToday,
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("daily_checkin_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                if (alreadyCheckedInToday) {
                                                    String.format(Locale.getDefault(), s.dailyCheckinCompletedFormat, currentDay)
                                                } else {
                                                    String.format(Locale.getDefault(), s.dailyCheckinDayFormat, currentDay)
                                                }
                                            )
                                        }
                                    }

                                    if (isCreator && status == PackStatus.WAITING_FOR_MEMBERS) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        TextButton(
                                            onClick = {
                                                actionBusy = true
                                                scope.launch {
                                                    val res = onCancelPack()
                                                    actionBusy = false
                                                    res.onSuccess {
                                                        feedbackBanner = s.groupCancelledStatus
                                                    }.onFailure {
                                                        feedbackBanner = friendlyFirestoreMessage(it, s.errorGeneric)
                                                    }
                                                }
                                            },
                                            enabled = !actionBusy,
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(s.cancelGroupBtn, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Timer,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (isBeforeTestingStart || pack.testingStartsAt == null) {
                                                        s.setupDayStartsIn
                                                    } else {
                                                        s.todayEndsIn
                                                    },
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = String.format(Locale.getDefault(), s.dayOfTotalFormat, currentDay, pack.durationDays),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (pack.testingStartsAt != null && isBeforeTestingStart) {
                                                countdownHms
                                            } else {
                                                todayEndsHms
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentDay.toFloat() / pack.durationDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.todaysWorkTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = s.todaysWorkSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(
                                            label = String.format(Locale.getDefault(), s.installedCountBadgeFormat, installedCount, otherMemberApps.size),
                                            containerColor = EmeraldContainer,
                                            contentColor = EmeraldSuccess
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val installProgress = if (otherMemberApps.isEmpty()) 0f else installedCount.toFloat() / otherMemberApps.size.toFloat()
                                    LinearProgressIndicator(
                                        progress = { installProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = EmeraldSuccess,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }

                        if (isMember && myMember != null && myMember.appId.isNotBlank()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = s.yourAppInGroupTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppIconAvatar(
                                                appName = myMember.appName.ifBlank { userDisplayName },
                                                iconBase64 = myMember.appIconBase64,
                                                iconUrl = myMember.appIconUrl,
                                                size = 40.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(myMember.appName, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = String.format(
                                                        Locale.getDefault(),
                                                        s.devsOpenedTodayFormat,
                                                        myAppOpenedTodayCount,
                                                        otherMemberApps.size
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

                        if (isMember) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = String.format(Locale.getDefault(), s.testedByUserFormat, userDisplayName),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatBox(value = "$daysDoneCount/${pack.durationDays}", label = s.daysDoneLabel, modifier = Modifier.weight(1f))
                                            StatBox(value = "$missedDaysCount", label = s.missedLabel, modifier = Modifier.weight(1f))
                                            StatBox(value = "$installedCount/${otherMemberApps.size} ✓", label = s.blueTicksLabel, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = String.format(Locale.getDefault(), s.groupMembersHeaderFormat, members.size, targetTesters),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (members.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.Groups,
                                    title = s.waitingForMembersTitle,
                                    subtitle = s.waitingForMembersSubtitle
                                )
                            }
                        } else {
                            items(members, key = { it.id }) { member ->
                                val memberAppId = member.appId.ifBlank { pack.appId }
                                val isInstalled = memberAppId in myInstalledIds
                                val isSelf = member.userId == currentUserId
                                val isRemoved = member.status == "KICKED" || member.status == "REMOVED"
                                val peerBlueTicks = members.count { other ->
                                    other.userId != member.userId && other.status == "ACTIVE" && memberAppId in other.installedAppIds
                                }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (memberAppId.isNotBlank()) {
                                                onViewApp(memberAppId)
                                            } else {
                                                onOpenMemberProfile(member.userId)
                                            }
                                        }
                                        .testTag("group_member_card_${member.userId}"),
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
                                        AppIconAvatar(
                                            appName = member.appName.ifBlank { member.displayName },
                                            iconBase64 = member.appIconBase64,
                                            iconUrl = member.appIconUrl,
                                            size = 48.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = member.appName.ifBlank {
                                                        String.format(Locale.getDefault(), s.memberAppFallbackFormat, member.displayName)
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (peerBlueTicks > 0 && !isRemoved) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Verified,
                                                        contentDescription = s.blueTicksLabel,
                                                        tint = RoyalBlue,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = String.format(
                                                    Locale.getDefault(),
                                                    s.peerBlueTicksFormat,
                                                    member.developerName.ifBlank { member.displayName },
                                                    peerBlueTicks
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        when {
                                            isRemoved -> StatusBadge(
                                                label = s.removedBadge,
                                                containerColor = RoseContainer,
                                                contentColor = RoseDanger
                                            )
                                            isSelf -> StatusBadge(
                                                label = s.yourAppBadge,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                            isInstalled -> Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = s.blueTicksLabel,
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = s.activeTickBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSuccess,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            else -> StatusBadge(
                                                label = s.statusActive,
                                                containerColor = EmeraldContainer,
                                                contentColor = EmeraldSuccess
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isMember && !isCreator && status != PackStatus.COMPLETED && status != PackStatus.CANCELLED) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = RoseContainer.copy(alpha = 0.7f)),
                                    border = BorderStroke(1.5.dp, RoseDanger),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.WarningAmber,
                                                contentDescription = null,
                                                tint = RoseDanger,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = s.leavingPenaltiesTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = RoseDanger
                                            )
                                        }
                                        Text(
                                            text = String.format(Locale.getDefault(), s.leavingPenaltiesBodyFormat, pack.entryCostSparks),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoseDanger,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Button(
                                            onClick = { showLeaveConfirmDialog = true },
                                            enabled = !actionBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .testTag("leave_group_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(s.leaveGroupBtn, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format(Locale.getDefault(), s.testingTimelineTitleFormat, pack.durationDays),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = s.fourteenDayRuleHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(timeline, key = { it.dayNumber }) { slot ->
                            val (icon, tint, bg, label) = when (slot.status) {
                                "CHECKED_IN" -> Quad(Icons.Default.CheckCircle, EmeraldSuccess, EmeraldContainer, s.checkedInStatus)
                                "TODAY" -> Quad(Icons.Default.Schedule, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, s.todayCheckinStatus)
                                "MISSED" -> Quad(Icons.Default.WarningAmber, RoseDanger, RoseContainer, s.missedPenaltyStatus)
                                else -> Quad(Icons.Default.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant, s.upcomingStatus)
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
                                        val slotTitle = if (slot.dateLabel.startsWith("Day ")) {
                                            String.format(Locale.getDefault(), s.dayNumberFormat, slot.dayNumber)
                                        } else {
                                            String.format(Locale.getDefault(), s.dayDateFormat, slot.dayNumber, slot.dateLabel)
                                        }
                                        Text(
                                            text = slotTitle,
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
                                            label = s.feedbackLoggedBadge,
                                            containerColor = EmeraldContainer,
                                            contentColor = EmeraldSuccess
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                color = AmberContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), s.complianceNoticeFormat, pack.durationDays),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarning,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (showDailyAppsSheet) {
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { showDailyAppsSheet = false },
                            sheetState = sheetState
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = s.dailyCheckinAppsTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        s.testedRewardProgressFormat,
                                        installedCount,
                                        otherMemberApps.size,
                                        pack.durationDays,
                                        pack.durationDays
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(280.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(otherMemberApps, key = { it.id }) { peer ->
                                        val isInstalled = peer.appId in myInstalledIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppIconAvatar(
                                                appName = peer.appName.ifBlank { peer.displayName },
                                                iconBase64 = peer.appIconBase64,
                                                iconUrl = peer.appIconUrl,
                                                size = 40.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(peer.appName.ifBlank { peer.displayName }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    text = if (isInstalled) s.installedVerifiedMsg else s.tapTestVerifyMsg,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isInstalled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    showDailyAppsSheet = false
                                                    onViewApp(peer.appId)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(if (isInstalled) s.openBtn else s.testBtn)
                                            }
                                        }
                                    }
                                }
                                if (isMember && status == PackStatus.ACTIVE) {
                                    Button(
                                        onClick = {
                                            showDailyAppsSheet = false
                                            onOpenDailyCheckIn(pack.id, currentDay)
                                        },
                                        enabled = !alreadyCheckedInToday,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            if (alreadyCheckedInToday) {
                                                String.format(Locale.getDefault(), s.dailyCheckinCompletedFormat, currentDay)
                                            } else {
                                                String.format(Locale.getDefault(), s.logDayFeedbackFormat, currentDay)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showLeaveConfirmDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!actionBusy) showLeaveConfirmDialog = false },
                            title = { Text(s.leaveActiveGroupTitle) },
                            text = {
                                Text(String.format(Locale.getDefault(), s.leaveActiveGroupBodyFormat, pack.entryCostSparks))
                            },
                            confirmButton = {
                                Button(
                                    enabled = !actionBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                    onClick = {
                                        actionBusy = true
                                        scope.launch {
                                            val res = onLeavePack(pack)
                                            actionBusy = false
                                            showLeaveConfirmDialog = false
                                            res.onSuccess {
                                                feedbackBanner = extras.groupLeftBanner
                                            }.onFailure {
                                                feedbackBanner = friendlyFirestoreMessage(it, s.errorGeneric)
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (actionBusy) s.leavingBtn else s.leaveGroupBtn)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showLeaveConfirmDialog = false }) { Text(s.cancel) }
                            }
                        )
                    }

                    if (showJoinAgreementDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!actionBusy) showJoinAgreementDialog = false },
                            title = { Text(s.volunteerAgreementTitle) },
                            text = {
                                Column {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            s.volunteerAgreementBodyFormat,
                                            pack.durationDays,
                                            pack.durationDays,
                                            targetTesters
                                        ),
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
                                            text = s.acceptAgreementCheckbox,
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
                                                    String.format(Locale.getDefault(), extras.groupFullBannerFormat, pack.durationDays)
                                                } else {
                                                    String.format(Locale.getDefault(), extras.groupJoinedBannerFormat, targetTesters)
                                                }
                                            }.onFailure { err ->
                                                feedbackBanner = friendlyFirestoreMessage(err, s.errorGeneric)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("confirm_join_pack_button")
                                ) {
                                    Text(if (actionBusy) s.joiningBtn else s.joinGroupPlain)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showJoinAgreementDialog = false }) {
                                    Text(s.cancel)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupRuleStepRow(stepNumber: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GroupRuleMetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun StatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
