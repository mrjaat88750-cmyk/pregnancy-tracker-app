package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.TrustLevel
import com.example.data.model.UserAccount
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.components.UserAvatar
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    userAccount: UserAccount,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSparks: () -> Unit,
    onOpenTrustScore: () -> Unit,
    onOpenTestingReport: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenGuidelines: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenContactSupport: () -> Unit,
    onOpenReportIssue: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Profile")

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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UserAvatar(
                            displayName = userAccount.displayName,
                            avatarUrl = userAccount.avatarUrl,
                            size = 76.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(userAccount.displayName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = userAccount.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusBadge(
                            label = TrustLevel.fromString(userAccount.trustLevel).label,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        if (userAccount.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = userAccount.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileMetric("Sparks", "${userAccount.sparksBalance}", onOpenSparks)
                            ProfileMetric("Trust", "${userAccount.trustScore}", onOpenTrustScore)
                            ProfileMetric("Joined", "${userAccount.packsJoinedCount}", onOpenTestingReport)
                            ProfileMetric("Completed", "${userAccount.completedPacksCount}", onOpenTestingReport)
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
                    Column {
                        ProfileMenuItem(Icons.Default.Edit, "Edit Profile", "profile_edit", onEditProfile)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Bolt, "Sparks History", "profile_sparks", onOpenSparks)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Shield, "Trust Score Details", "profile_trust", onOpenTrustScore)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Assessment, "Testing Report", "profile_report", onOpenTestingReport)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Notifications, "Notifications", "profile_notifications", onOpenNotifications)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Settings, "Settings", "profile_settings", onOpenSettings)
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        ProfileMenuItem(Icons.Default.PrivacyTip, "Privacy Policy", "profile_privacy", onOpenPrivacyPolicy)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Description, "Terms and Conditions", "profile_terms", onOpenTerms)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Gavel, "Community Guidelines", "profile_guidelines", onOpenGuidelines)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.AutoMirrored.Filled.HelpOutline, "FAQ", "profile_faq", onOpenFaq)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.SupportAgent, "Contact Support", "profile_support", onOpenContactSupport)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Flag, "Report an Issue", "profile_report_issue", onOpenReportIssue)
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        ProfileMenuItem(Icons.AutoMirrored.Filled.Logout, "Logout", "profile_logout", onLogout)
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDeleteDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("profile_delete_account"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = "Delete Account",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Delete Account & Data",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteDialog = false },
            title = { Text("Delete Account & Data?") },
            text = {
                Column {
                    Text(
                        "This permanently removes your TestCircle profile, submitted apps, check-in logs, notifications, and associated records.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (deleteError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            deleteError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        deleteError = null
                        scope.launch {
                            val res = onDeleteAccount()
                            deleting = false
                            res.onSuccess { showDeleteDialog = false }
                                .onFailure { err ->
                                    deleteError = friendlyFirestoreMessage(
                                        err,
                                        "For security, sign out and back in before deleting your account."
                                    )
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (deleting) "Deleting..." else "Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EditProfileScreen(
    userAccount: UserAccount,
    onBackClick: () -> Unit,
    onSaveProfile: suspend (displayName: String, bio: String, avatarUrl: String) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var displayName by remember(userAccount.displayName) { mutableStateOf(userAccount.displayName) }
    var bio by remember(userAccount.bio) { mutableStateOf(userAccount.bio) }
    var avatarUrl by remember(userAccount.avatarUrl) { mutableStateOf(userAccount.avatarUrl) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Edit Profile", onBackClick = onBackClick)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(displayName = displayName.ifBlank { "T" }, avatarUrl = avatarUrl, size = 64.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(userAccount.email, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "User ID: ${userAccount.userId.take(10)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Developer / Tester Bio") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio")
                )

                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text("Avatar Image URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        errorMsg = null
                        saving = true
                        scope.launch {
                            val res = onSaveProfile(displayName, bio, avatarUrl)
                            saving = false
                            res.onSuccess { onBackClick() }
                                .onFailure { err -> errorMsg = friendlyFirestoreMessage(err, "Unable to update profile.") }
                        }
                    },
                    enabled = !saving && displayName.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Save Profile Changes")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBackClick: () -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onNotificationToggle: (String, Boolean) -> Unit,
    onHideBioToggle: (Boolean) -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Settings", onBackClick = onBackClick)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name}")
                            )
                        }
                    }
                }
            }

            // Language Preferences
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Language Preference", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en" to "English", "es" to "Español", "hi" to "हिन्दी", "de" to "Deutsch").forEach { (code, label) ->
                            FilterChip(
                                selected = preferences.languageCode == code,
                                onClick = { onLanguageChanged(code) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Notification Preferences
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                    NotificationSwitchRow("Enable Community Notifications", preferences.notifyMaster) { onNotificationToggle("master", it) }
                    HorizontalDivider()
                    NotificationSwitchRow("New Pack Available", preferences.notifyNewPacks) { onNotificationToggle("new_packs", it) }
                    NotificationSwitchRow("Pack Membership Updates", preferences.notifyMembership) { onNotificationToggle("membership", it) }
                    NotificationSwitchRow("Pack Starting Reminder", preferences.notifyPackStarting) { onNotificationToggle("starting", it) }
                    NotificationSwitchRow("Daily Check-in Reminder", preferences.notifyDailyReminder) { onNotificationToggle("daily", it) }
                    NotificationSwitchRow("New Feedback Alerts", preferences.notifyNewFeedback) { onNotificationToggle("feedback", it) }
                    NotificationSwitchRow("Pack Completion Alerts", preferences.notifyPackCompleted) { onNotificationToggle("completed", it) }
                    NotificationSwitchRow("Account Security Updates", preferences.notifySecurityUpdates) { onNotificationToggle("security", it) }
                }
            }

            // Privacy & Safety
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Account Privacy & Safety", style = MaterialTheme.typography.titleMedium)
                    NotificationSwitchRow(
                        label = "Hide bio on public member profile",
                        checked = preferences.hideBioFromPublic,
                        onCheckedChange = onHideBioToggle
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBlockedUsers() }
                            .padding(vertical = 8.dp)
                            .testTag("settings_blocked_users"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Blocked Users", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Account Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Logout")
                }
                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Delete Data")
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Request Account & Data Deletion") },
            text = {
                Column {
                    Text("All your profile data, apps, check-ins, and account credentials will be permanently deleted.")
                    if (deleteError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(deleteError.orEmpty(), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onDeleteAccount()
                                .onSuccess { showDeleteDialog = false }
                                .onFailure { deleteError = friendlyFirestoreMessage(it, "Please re-authenticate before deleting.") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotificationSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
