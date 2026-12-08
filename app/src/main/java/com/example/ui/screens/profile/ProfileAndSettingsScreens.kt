package com.example.ui.screens.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.TrustLevel
import com.example.data.model.UserAccount
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedCleanDeveloperBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.util.AppVerificationHelper
import com.example.util.WorldLanguages
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ProfileScreen(
    userAccount: UserAccount,
    currentLanguageCode: String = "en",
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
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
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val groupEmail = context.getString(R.string.google_group_email)
    val groupUrl = context.getString(R.string.google_group_url)
    var copiedGroupEmail by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val currentLanguage = remember(currentLanguageCode) { WorldLanguages.findByCode(currentLanguageCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.profileTitle)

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
                            label = s.trustLevelLabel(TrustLevel.fromString(userAccount.trustLevel)),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        if (userAccount.verifiedCleanDeveloper) {
                            Spacer(modifier = Modifier.height(8.dp))
                            VerifiedCleanDeveloperBadge()
                        }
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
                            val coinsMetric = if (AppVerificationHelper.isAdminEmail(userAccount.email)) {
                                s.coinsDisplay(userAccount.sparksBalance, userAccount.email)
                            } else {
                                "${userAccount.sparksBalance}"
                            }
                            ProfileMetric(s.coinsLabel, coinsMetric, onOpenSparks)
                            ProfileMetric(s.trustLabel, "${userAccount.trustScore}", onOpenTrustScore)
                            ProfileMetric(s.joinedLabel, "${userAccount.packsJoinedCount}", onOpenTestingReport)
                            ProfileMetric(s.completedShortLabel, "${userAccount.completedPacksCount}", onOpenTestingReport)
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.googleGroupSetupTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = String.format(Locale.getDefault(), s.googleGroupSetupSubtitleFormat, userAccount.email),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = groupEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(groupEmail))
                                        copiedGroupEmail = true
                                    },
                                    modifier = Modifier.testTag("profile_copy_group_email")
                                ) {
                                    Text(if (copiedGroupEmail) s.copied else s.copy)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(groupUrl)))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_open_google_group"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.openGoogleGroupBtn)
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
                        ProfileMenuItem(Icons.Default.Edit, s.editProfileLabel, "profile_edit", onEditProfile)
                        HorizontalDivider()
                        ProfileMenuItem(
                            Icons.Default.Language,
                            "${s.changeLanguageLabel} (${currentLanguage.nativeName})",
                            "profile_change_language",
                            onOpenLanguagePicker
                        )
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Bolt, s.sparksHistoryLabel, "profile_sparks", onOpenSparks)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Shield, s.trustScoreDetailsLabel, "profile_trust", onOpenTrustScore)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Assessment, s.testingReportLabel, "profile_report", onOpenTestingReport)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Notifications, s.notificationsLabel, "profile_notifications", onOpenNotifications)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Settings, s.settingsLabel, "profile_settings", onOpenSettings)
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
                        ProfileMenuItem(Icons.Default.PrivacyTip, s.privacyPolicyLabel, "profile_privacy", onOpenPrivacyPolicy)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Description, s.termsConditionsLabel, "profile_terms", onOpenTerms)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Gavel, s.communityGuidelinesLabel, "profile_guidelines", onOpenGuidelines)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.AutoMirrored.Filled.HelpOutline, s.faqLabel, "profile_faq", onOpenFaq)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.SupportAgent, s.contactSupportLabel, "profile_support", onOpenContactSupport)
                        HorizontalDivider()
                        ProfileMenuItem(Icons.Default.Flag, s.reportIssueLabel, "profile_report_issue", onOpenReportIssue)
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
                        ProfileMenuItem(Icons.AutoMirrored.Filled.Logout, s.logoutLabel, "profile_logout", onLogout)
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
                                contentDescription = s.deleteAccountDataLabel,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = s.deleteAccountDataLabel,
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
            title = { Text(s.deleteAccountDialogTitle) },
            text = {
                Column {
                    Text(
                        s.deleteAccountDialogBody,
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
                                    deleteError = friendlyFirestoreMessage(err, extras.reauthBeforeDeleteMsg)
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (deleting) s.deletingBtn else s.deletePermanentlyBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(s.cancel) }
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
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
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
        TestCircleTopBar(title = s.editProfileTitle, onBackClick = onBackClick)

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
                            String.format(Locale.getDefault(), s.userIdPrefixFormat, userAccount.userId.take(10)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(s.displayNameReqLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(s.devBioLabel) },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio")
                )

                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text(s.avatarUrlLabel) },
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
                                .onFailure { err -> errorMsg = friendlyFirestoreMessage(err, extras.unableUpdateProfileMsg) }
                        }
                    },
                    enabled = !saving && displayName.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(s.saveProfileChangesBtn)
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
    onOpenLanguagePicker: () -> Unit = {},
    onNotificationToggle: (String, Boolean) -> Unit,
    onHideBioToggle: (Boolean) -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    val selectedLang = remember(preferences.languageCode) { WorldLanguages.findByCode(preferences.languageCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.settingsLabel, onBackClick = onBackClick)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(s.appearanceTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                label = { Text(s.themeModeLabel(mode)) },
                                modifier = Modifier.testTag("theme_${mode.name}")
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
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
                            Text(s.changeLanguageLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${selectedLang.nativeName} (${selectedLang.englishName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenLanguagePicker,
                            modifier = Modifier.testTag("settings_all_languages_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(s.allLanguagesBtn)
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.notificationPrefsTitle, style = MaterialTheme.typography.titleMedium)
                    NotificationSwitchRow(s.notifyMaster, preferences.notifyMaster) { onNotificationToggle("master", it) }
                    HorizontalDivider()
                    NotificationSwitchRow(s.notifyNewPacks, preferences.notifyNewPacks) { onNotificationToggle("new_packs", it) }
                    NotificationSwitchRow(s.notifyMembership, preferences.notifyMembership) { onNotificationToggle("membership", it) }
                    NotificationSwitchRow(s.notifyStarting, preferences.notifyPackStarting) { onNotificationToggle("starting", it) }
                    NotificationSwitchRow(s.notifyDaily, preferences.notifyDailyReminder) { onNotificationToggle("daily", it) }
                    NotificationSwitchRow(s.notifyFeedback, preferences.notifyNewFeedback) { onNotificationToggle("feedback", it) }
                    NotificationSwitchRow(s.notifyCompleted, preferences.notifyPackCompleted) { onNotificationToggle("completed", it) }
                    NotificationSwitchRow(s.notifySecurity, preferences.notifySecurityUpdates) { onNotificationToggle("security", it) }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.privacySafetyTitle, style = MaterialTheme.typography.titleMedium)
                    NotificationSwitchRow(
                        label = s.hideBioSwitch,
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
                        Text(s.blockedUsersTitle, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                    HorizontalDivider()
                    Text(
                        text = extras.localDataStorageNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.logoutLabel)
                }
                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.deleteDataBtn)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(s.deleteDataDialogTitle) },
            text = {
                Column {
                    Text(s.deleteDataDialogBody)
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
                                .onFailure { deleteError = friendlyFirestoreMessage(it, extras.reauthShortMsg) }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.confirmDeleteBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(s.cancel) }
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
