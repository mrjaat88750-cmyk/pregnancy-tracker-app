package com.example.ui.screens.info

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockedUser
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.UserReport
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.i18n.SectionCopy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FaqScreen(onBackClick: () -> Unit) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.faqTitle, onBackClick = onBackClick)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(s.faqItems) { item ->
                var expanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.question,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.answer,
                                    style = MaterialTheme.typography.bodyMedium,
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

@Composable
fun CommunityGuidelinesScreen(onBackClick: () -> Unit) {
    val s = LocalAppStrings.current
    DocumentInfoScreen(
        title = s.communityGuidelinesLabel,
        sections = s.guidelinesSections,
        onBackClick = onBackClick
    )
}

@Composable
fun PrivacyPolicyScreen(onBackClick: () -> Unit) {
    val s = LocalAppStrings.current
    DocumentInfoScreen(
        title = s.privacyPolicyLabel,
        sections = s.privacySections,
        onBackClick = onBackClick
    )
}

@Composable
fun TermsScreen(onBackClick: () -> Unit) {
    val s = LocalAppStrings.current
    DocumentInfoScreen(
        title = s.termsConditionsLabel,
        sections = s.termsSections,
        onBackClick = onBackClick
    )
}

@Composable
private fun DocumentInfoScreen(
    title: String,
    sections: List<SectionCopy>,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = title, onBackClick = onBackClick)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections) { section ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(section.heading, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContactSupportScreen(
    onBackClick: () -> Unit,
    onOpenReportIssue: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.contactSupportTitle, onBackClick = onBackClick)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.humanSupportTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = s.humanSupportBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = s.supportEmailLine,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@testcircle.community"))
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.emailSupportTeamBtn)
                    }
                    OutlinedButton(
                        onClick = onOpenReportIssue,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.submitSafetyReportBtn)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportIssueScreen(
    initialTargetType: ReportTargetType,
    initialTargetId: String,
    myReportsState: UiState<List<UserReport>>,
    onBackClick: () -> Unit,
    onSubmitReport: suspend (ReportTargetType, String, ReportReason, String) -> Result<Unit>
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val scope = rememberCoroutineScope()
    var targetType by remember { mutableStateOf(initialTargetType) }
    var targetId by remember { mutableStateOf(initialTargetId.ifBlank { "general" }) }
    var reason by remember {
        mutableStateOf(
            if (initialTargetType == ReportTargetType.BROKEN_URL) ReportReason.BROKEN_LINK
            else ReportReason.SPAM
        )
    }
    var details by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var submittedSuccess by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.reportIssueTitle, onBackClick = onBackClick)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.reportInfoBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (submittedSuccess) {
                item {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = s.reportSuccessBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            item {
                Text(s.whatReportingLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportTargetType.entries.forEach { t ->
                        FilterChip(
                            selected = targetType == t,
                            onClick = { targetType = t },
                            label = { Text(s.reportTargetLabel(t)) }
                        )
                    }
                }
            }

            item {
                Text(s.reasonLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportReason.entries.forEach { r ->
                        FilterChip(
                            selected = reason == r,
                            onClick = { reason = r },
                            label = { Text(s.reportReasonLabel(r)) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = targetId,
                    onValueChange = { targetId = it },
                    label = { Text(s.referenceIdLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(s.detailsReviewLabel) },
                    placeholder = { Text(s.detailsReviewHint) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("report_details_input")
                )
            }

            if (errorMsg != null) {
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        errorMsg = null
                        submittedSuccess = false
                        submitting = true
                        scope.launch {
                            val res = onSubmitReport(targetType, targetId, reason, details)
                            submitting = false
                            res.onSuccess {
                                details = ""
                                submittedSuccess = true
                            }.onFailure { err ->
                                errorMsg = friendlyFirestoreMessage(err, extras.unableSubmitReportMsg)
                            }
                        }
                    },
                    enabled = !submitting && targetId.isNotBlank() && details.trim().length >= 10,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_report_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(s.submitReportReviewBtn)
                }
            }

            item {
                Text(s.yourSubmittedReportsTitle, style = MaterialTheme.typography.titleMedium)
            }

            when (myReportsState) {
                is UiState.Loading -> item { LoadingStateView(s.loadingReports) }
                is UiState.Error -> item { ErrorStateView(myReportsState.message) }
                is UiState.Success -> {
                    if (myReportsState.data.isEmpty()) {
                        item {
                            Text(
                                text = s.noSubmittedReports,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(myReportsState.data, key = { it.id }) { report ->
                            val parsedType = ReportTargetType.entries.firstOrNull { it.name == report.targetType }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (parsedType != null) s.reportTargetLabel(parsedType) else report.targetType,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        StatusBadge(
                                            label = s.queuedReviewBadge,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(report.details, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        DateTimeUtils.formatDateTime(report.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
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
fun BlockedUsersScreen(
    blockedUsersState: UiState<List<BlockedUser>>,
    onBackClick: () -> Unit,
    onUnblockUser: (String) -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.blockedUsersTitle, onBackClick = onBackClick)

        when (blockedUsersState) {
            is UiState.Loading -> LoadingStateView(s.loadingBlockedUsers)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(blockedUsersState.message) }
            is UiState.Success -> {
                if (blockedUsersState.data.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Block,
                            title = s.blockedUsersEmptyTitle,
                            subtitle = s.blockedUsersEmptySubtitle
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(blockedUsersState.data, key = { it.id }) { blocked ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(blocked.blockedUserName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = String.format(
                                                Locale.getDefault(),
                                                s.blockedDateFormat,
                                                DateTimeUtils.formatDate(blocked.createdAt)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onUnblockUser(blocked.blockedUserId) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(s.unblockBtn)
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
