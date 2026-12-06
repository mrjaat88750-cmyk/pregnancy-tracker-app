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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch

@Composable
fun FaqScreen(onBackClick: () -> Unit) {
    val faqs = remember {
        listOf(
            "What is a 12-tester, 14-day Testing Pack?" to
                "A Testing Pack brings together 12 volunteer Android developers to test an app over 14 consecutive days with daily check-ins and honest feedback. The 14-day timer starts only once all 12 eligible volunteers join.",
            "Does completing a Testing Pack guarantee Google Play approval?" to
                "No. TestCircle provides genuine community testing collaboration, not guaranteed Play Store approval. Developers remain responsible for meeting Google Play's policies and testing requirements.",
            "What are Sparks and how do they work?" to
                "Sparks are virtual community recognition points earned from daily testing check-ins and constructive feedback. They have zero cash value, cannot be withdrawn or transferred, and are never awarded for Play Store ratings or positive reviews.",
            "How is my Trust Score calculated?" to
                "New verified accounts start at 50/100. Completing daily check-ins (+2) and finishing 14-day cycles (+5) increases your Trust Score, while leaving an active pack early reduces it (-5).",
            "Can I report broken Play Store links or spam?" to
                "Yes. Every app listing, chat message, and member profile includes a Report action. Reports are securely logged and queued for human review through support@testcircle.community."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Frequently Asked Questions", onBackClick = onBackClick)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(faqs) { (q, a) ->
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
                                text = q,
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
                                    text = a,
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
    DocumentInfoScreen(
        title = "Community Guidelines",
        sections = listOf(
            "Genuine Volunteer Collaboration" to
                "All testing in TestCircle must be performed voluntarily by real developers. Never create duplicate accounts, automated bots, or fake tester entries.",
            "No Paid or Incentivized Play Store Reviews" to
                "Never request, offer, or exchange Sparks, money, or favors for 5-star ratings or positive Google Play reviews. Feedback must remain honest and constructive.",
            "Respectful & Constructive Feedback" to
                "Focus feedback on app functionality, usability, reproducible bugs, and actionable improvements. Harassment, hate speech, and spam are strictly prohibited.",
            "Text-Only Pack Chat Safety" to
                "Pack chat rooms are text-only. Sharing APK/EXE executables, spam links, or private personal contact information in public spaces is not allowed."
        ),
        onBackClick = onBackClick
    )
}

@Composable
fun PrivacyPolicyScreen(onBackClick: () -> Unit) {
    DocumentInfoScreen(
        title = "Privacy Policy",
        sections = listOf(
            "Information We Collect" to
                "When you sign in with Google, TestCircle stores your Firebase user ID, display name, email address (kept private to your account), optional avatar URL, bio, 18+ age confirmation, and your voluntary app/pack testing records.",
            "How We Use Your Data" to
                "Your data is used strictly to operate community app discovery, 14-day Testing Packs, daily check-in timelines, Trust Score reliability metrics, notifications, and safety reporting. We never sell user data or run third-party ad trackers.",
            "Public vs. Private Data Isolation" to
                "Your email address, notification tokens, and Sparks ledger remain private to your authenticated account. Only your display name, optional bio, avatar, and public Trust Level are visible to fellow pack members.",
            "Account & Data Deletion" to
                "You can delete your TestCircle account and associated records anytime from Profile -> Delete Account & Data or Settings -> Delete Data."
        ),
        onBackClick = onBackClick
    )
}

@Composable
fun TermsScreen(onBackClick: () -> Unit) {
    DocumentInfoScreen(
        title = "Terms and Conditions",
        sections = listOf(
            "Eligibility (18+)" to
                "TestCircle is restricted to users aged 18 or older. By creating a profile, you confirm you meet the minimum age requirement.",
            "No Guarantee of Google Play Production Approval" to
                "Joining or completing a 14-day Testing Pack does not guarantee Google Play Console production approval. App developers remain solely responsible for compliance with Google Play policies and testing criteria.",
            "Virtual Sparks Disclaimer" to
                "Sparks are non-monetary recognition points with zero cash value, no transferability, and no financial payout.",
            "Moderation & Safety" to
                "Abuse, broken-link, and spam reports submitted in-app are recorded for human review by the TestCircle support team at support@testcircle.community."
        ),
        onBackClick = onBackClick
    )
}

@Composable
private fun DocumentInfoScreen(
    title: String,
    sections: List<Pair<String, String>>,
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
            items(sections) { (heading, body) ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = body,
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
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Contact Support", onBackClick = onBackClick)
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
                    Text("Human Support & Safety Review", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Need help with your Testing Pack, account deletion, or a community safety report? Contact our human support team directly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Support Email: support@testcircle.community",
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
                        Text("Email Support Team")
                    }
                    OutlinedButton(
                        onClick = onOpenReportIssue,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submit In-App Safety Report")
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
        TestCircleTopBar(title = "Report Issue", onBackClick = onBackClick)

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
                            text = "All reports are securely recorded and directed to our support process (support@testcircle.community) for human review.",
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
                                text = "Report submitted for human review. Thank you for helping keep TestCircle safe and accurate.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            item {
                Text("What are you reporting?", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportTargetType.entries.forEach { t ->
                        FilterChip(
                            selected = targetType == t,
                            onClick = { targetType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
            }

            item {
                Text("Reason", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportReason.entries.forEach { r ->
                        FilterChip(
                            selected = reason == r,
                            onClick = { reason = r },
                            label = { Text(r.label) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = targetId,
                    onValueChange = { targetId = it },
                    label = { Text("Reference / Listing / Message ID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Details for Human Review *") },
                    placeholder = { Text("Describe the broken URL, spam, or policy concern (min 10 characters)") },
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
                                errorMsg = friendlyFirestoreMessage(err, "Unable to submit report.")
                            }
                        }
                    },
                    enabled = !submitting && targetId.isNotBlank() && details.trim().length >= 10,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_report_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Submit Report for Human Review")
                }
            }

            item {
                Text("Your Submitted Reports", style = MaterialTheme.typography.titleMedium)
            }

            when (myReportsState) {
                is UiState.Loading -> item { LoadingStateView("Loading your reports...") }
                is UiState.Error -> item { ErrorStateView(myReportsState.message) }
                is UiState.Success -> {
                    if (myReportsState.data.isEmpty()) {
                        item {
                            Text(
                                text = "You have not submitted any reports.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(myReportsState.data, key = { it.id }) { report ->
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
                                        Text(report.targetType, style = MaterialTheme.typography.titleSmall)
                                        StatusBadge(
                                            label = "Queued for Human Review",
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Blocked Users", onBackClick = onBackClick)

        when (blockedUsersState) {
            is UiState.Loading -> LoadingStateView("Loading blocked users...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(blockedUsersState.message) }
            is UiState.Success -> {
                if (blockedUsersState.data.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Block,
                            title = "No Blocked Users",
                            subtitle = "Members you block from Pack Chat or Member Profiles will appear here."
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
                                            text = "Blocked ${DateTimeUtils.formatDate(blocked.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onUnblockUser(blocked.blockedUserId) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Unblock")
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
