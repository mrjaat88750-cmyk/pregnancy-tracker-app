package com.example.ui.screens.home

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.AppNotification
import com.example.data.model.AppStats
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackMember
import com.example.data.model.PackStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.SparksTransaction
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.model.TrustLevel
import com.example.data.model.UserAccount
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.AppListingCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.GradientBannerCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.components.TestingPackCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedCleanDeveloperBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnCyanContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftCyan
import com.example.ui.viewmodel.HomeTestProgress
import com.example.ui.viewmodel.UiState
import com.example.util.AppVerificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val categoryFilterLabels = listOf(
    "All Apps",
    AppCategory.GAMES.displayName,
    AppCategory.EDUCATION.displayName,
    AppCategory.TOOLS.displayName,
    AppCategory.PRODUCTIVITY.displayName,
    AppCategory.ENTERTAINMENT.displayName
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentUserId: String,
    userAccount: UserAccount,
    publishedAppsState: UiState<List<SubmittedApp>>,
    sparksTransactionsState: UiState<List<SparksTransaction>>,
    notificationsState: UiState<List<AppNotification>>,
    appStatsState: UiState<AppStats?> = UiState.Success(null),
    homeTestProgressMap: Map<String, HomeTestProgress> = emptyMap(),
    initialCategoryFilter: String = "All Apps",
    onCategoryFilterChanged: (String) -> Unit = {},
    currentAppsLimit: Long = 25L,
    onLoadMoreApps: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSparks: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onOpenAddApp: () -> Unit,
    onVerifyStep1Installed: (SubmittedApp) -> Boolean = { false },
    onStartStep2Session: (SubmittedApp) -> Boolean = { false },
    onRefreshStep2Timer: (SubmittedApp) -> Unit = {},
    onVerifyReviewScreenshot: (SubmittedApp, Uri) -> Unit = { _, _ -> },
    onCompleteStep3Review: (SubmittedApp) -> Unit = {},
    onTestAppNow: suspend (SubmittedApp) -> Result<Boolean> = { Result.success(false) }
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    val normalizedInitialCat = remember(initialCategoryFilter) {
        if (initialCategoryFilter.isBlank() || initialCategoryFilter == "All") "All Apps" else initialCategoryFilter
    }
    var selectedCategory by remember(normalizedInitialCat) { mutableStateOf(normalizedInitialCat) }
    var selectedApp by remember { mutableStateOf<SubmittedApp?>(null) }
    var testingBusy by remember { mutableStateOf(false) }
    var sheetFeedback by remember { mutableStateOf<String?>(null) }
    var lastClaimedApp by remember { mutableStateOf<SubmittedApp?>(null) }
    var sparksEarnedDialogApp by remember { mutableStateOf<SubmittedApp?>(null) }

    val appStats = (appStatsState as? UiState.Success)?.data
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.readFlag } ?: 0

    // Real daily count computed from Firestore sparksTransactions for today
    val todayTestedCount = remember(sparksTransactionsState) {
        val list = (sparksTransactionsState as? UiState.Success)?.data.orEmpty()
        val calToday = java.util.Calendar.getInstance()
        val calTx = java.util.Calendar.getInstance()
        list.count { tx ->
            if (tx.reason != "APP_INSTALL_TEST") return@count false
            val date = tx.createdAt?.toDate() ?: return@count false
            calTx.time = date
            calTx.get(java.util.Calendar.YEAR) == calToday.get(java.util.Calendar.YEAR) &&
                calTx.get(java.util.Calendar.DAY_OF_YEAR) == calToday.get(java.util.Calendar.DAY_OF_YEAR)
        }.coerceAtMost(10)
    }

    // Keep selectedApp synchronized with real-time Firestore snapshot updates
    val liveSelectedApp = remember(selectedApp, publishedAppsState) {
        val id = selectedApp?.id ?: return@remember null
        val apps = (publishedAppsState as? UiState.Success)?.data.orEmpty()
        apps.firstOrNull { it.id == id } ?: selectedApp
    }

    // Pop "Sparks Earned!" dialog when Firestore reflects the verified completion
    LaunchedEffect(lastClaimedApp, publishedAppsState) {
        val target = lastClaimedApp ?: return@LaunchedEffect
        val apps = (publishedAppsState as? UiState.Success)?.data.orEmpty()
        val updated = apps.firstOrNull { it.id == target.id }
        if (updated != null && currentUserId in updated.testedByUids) {
            sparksEarnedDialogApp = updated
            lastClaimedApp = null
            selectedApp = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: Quick Apps, Notification Bell, Live Sparks Balance, Today Counter
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.quickAppsTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.quickAppsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = s.notificationsDesc
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clickable { onOpenSparks() }
                                .testTag("home_sparks_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.coinsDisplay(userAccount.sparksBalance, userAccount.email),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("home_daily_progress_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.todayCounter(todayTestedCount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                }
            }

            // Uninstall Warning Banner for the user if active
            if (userAccount.earlyUninstallWarningActive && userAccount.warningMessage.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RoseContainer),
                        border = BorderStroke(1.5.dp, RoseDanger),
                        modifier = Modifier.fillMaxWidth().testTag("home_uninstall_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = RoseDanger,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = userAccount.warningMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseDanger,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Early-Bird First 500 Users Offer Banner
            if (appStats != null &&
                appStats.totalUsers < AppVerificationHelper.EARLY_BIRD_USER_LIMIT &&
                appStats.totalListedApps < AppVerificationHelper.EARLY_BIRD_USER_LIMIT
            ) {
                item {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_early_bird_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.earlyBirdOffer(appStats.totalUsers),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchAppsHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoryFilterLabels.forEach { category ->
                        val chipLabel = if (category == "All Apps") s.allApps else s.appCategoryLabel(category)
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = category
                                onCategoryFilterChanged(category)
                            },
                            label = { Text(chipLabel) },
                            modifier = Modifier.testTag("home_filter_$category")
                        )
                    }
                }
            }

            // Real Listed Apps Feed from Firestore
            when (publishedAppsState) {
                is UiState.Loading -> item { LoadingStateView(s.loadingQuickApps) }
                is UiState.Error -> item { ErrorStateView(publishedAppsState.message) }
                is UiState.Success -> {
                    val filtered = publishedAppsState.data.filter { app ->
                        val catMatch = selectedCategory == "All Apps" ||
                            app.category.equals(selectedCategory, ignoreCase = true)
                        val queryMatch = searchQuery.isBlank() ||
                            app.appName.contains(searchQuery, ignoreCase = true) ||
                            app.developerName.contains(searchQuery, ignoreCase = true) ||
                            app.packageName.contains(searchQuery, ignoreCase = true) ||
                            app.description.contains(searchQuery, ignoreCase = true)
                        catMatch && queryMatch
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Apps,
                                title = s.noListedAppsTitle,
                                subtitle = s.noListedAppsSubtitle,
                                actionLabel = s.addAppToLibrary,
                                onAction = onOpenAddApp
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { app ->
                            val isOwn = app.ownerId == currentUserId
                            val alreadyTested = currentUserId in app.testedByUids
                            val testerCount = app.testedByUids.size.coerceAtLeast(app.testingActivityCount)
                            val targetTesters = app.targetTesters.coerceAtLeast(12)

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sheetFeedback = null
                                        selectedApp = app
                                    }
                                    .testTag("quick_app_row_${app.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIconAvatar(
                                            appName = app.appName,
                                            iconBase64 = app.iconBase64,
                                            iconUrl = app.iconUrl,
                                            size = 54.dp,
                                            cornerRadius = 14.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = s.byDeveloper(app.developerName),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = String.format(
                                                    s.testedSummaryFormat,
                                                    testerCount,
                                                    targetTesters,
                                                    s.formatExpiryCountdown(app.expiresAt)
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (app.ownerVerifiedClean) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                VerifiedCleanDeveloperBadge(compact = true)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        when {
                                            isOwn -> StatusBadge(
                                                label = s.yourAppBadge,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            alreadyTested -> StatusBadge(
                                                label = s.alreadyTestedBadge,
                                                containerColor = EmeraldContainer,
                                                contentColor = EmeraldSuccess
                                            )
                                            else -> StatusBadge(
                                                label = "+20 ⚡",
                                                containerColor = EmeraldContainer,
                                                contentColor = EmeraldSuccess
                                            )
                                        }
                                    }
                                    if (app.warningBannerMessage.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = RoseContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = app.warningBannerMessage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoseDanger,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (publishedAppsState.data.size >= currentAppsLimit && currentAppsLimit < 150L) {
                            item {
                                OutlinedButton(
                                    onClick = onLoadMoreApps,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("load_more_apps_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(extras.loadMoreAppsBtn)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenAddApp,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("home_add_app_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = s.addAppToLibrary)
        }
    }

    // Bottom Sheet for Testing an App from Quick Apps
    liveSelectedApp?.let { app ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isOwn = app.ownerId == currentUserId
        val alreadyTested = currentUserId in app.testedByUids
        val testerCount = app.testedByUids.size.coerceAtLeast(app.testingActivityCount)
        val targetTesters = app.targetTesters.coerceAtLeast(12)

        ModalBottomSheet(
            onDismissRequest = { if (!testingBusy) selectedApp = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconAvatar(
                        appName = app.appName,
                        iconBase64 = app.iconBase64,
                        iconUrl = app.iconUrl,
                        size = 60.dp,
                        cornerRadius = 16.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.byDeveloper(app.developerName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        label = s.appCategoryLabel(app.category),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }

                if (app.ownerVerifiedClean) {
                    VerifiedCleanDeveloperBadge()
                }

                // Description
                Text(
                    text = app.description.ifBlank { s.noDescriptionProvided },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Tester count & expiry countdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = String.format(s.testedShortFormat, testerCount, targetTesters),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.testerProgressLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = s.formatExpiryCountdown(app.expiresAt),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.listingWindowLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Optional Test Login Credentials with one-tap copy
                if (app.requiresTestLogin && (app.testLoginEmail.isNotBlank() || app.testLoginPassword.isNotBlank())) {
                    Surface(
                        color = CyanContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = s.testCredentialsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = OnCyanContainer
                            )
                            if (app.testLoginEmail.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${s.emailUsernameLabel}: ${app.testLoginEmail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnCyanContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(app.testLoginEmail))
                                        sheetFeedback = s.testEmailCopied
                                    }) {
                                        Text(s.copy)
                                    }
                                }
                            }
                            if (app.testLoginPassword.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${s.passwordLabel}: ${app.testLoginPassword}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnCyanContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(app.testLoginPassword))
                                        sheetFeedback = s.testPasswordCopied
                                    }) {
                                        Text(s.copy)
                                    }
                                }
                            }
                        }
                    }
                }

                if (sheetFeedback != null) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sheetFeedback.orEmpty(),
                            color = EmeraldSuccess,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Bottom Action Area
                when {
                    isOwn -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_app_your_app_badge")
                        ) {
                            Text(
                                text = s.yourAppBadge,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(vertical = 14.dp)
                                    .align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                    alreadyTested -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.playStoreUrl)))
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(s.openPlayStore)
                            }
                            Button(
                                onClick = {
                                    selectedApp = null
                                    onOpenAppDetails(app.id)
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(s.alreadyTestedBadge)
                            }
                        }
                    }
                    else -> {
                        val progress = homeTestProgressMap[app.id] ?: HomeTestProgress()
                        ThreeStepHomeVerificationSection(
                            app = app,
                            progress = progress,
                            onVerifyStep1 = { onVerifyStep1Installed(app) },
                            onStartStep2 = { onStartStep2Session(app) },
                            onRefreshStep2Timer = { onRefreshStep2Timer(app) },
                            onVerifyReviewScreenshot = { uri -> onVerifyReviewScreenshot(app, uri) },
                            onCompleteStep3 = {
                                lastClaimedApp = app
                                onCompleteStep3Review(app)
                            }
                        )
                    }
                }

                TextButton(
                    onClick = {
                        selectedApp = null
                        onOpenAppDetails(app.id)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(s.viewFullAppDetails)
                }
            }
        }
    }

    sparksEarnedDialogApp?.let { earnedApp ->
        AlertDialog(
            onDismissRequest = { sparksEarnedDialogApp = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = s.sparksEarnedTitle,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = s.sparksEarnedTitle,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = String.format(s.sparksEarnedBodyFormat, earnedApp.appName),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = s.sparksEarnedKeepNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { sparksEarnedDialogApp = null },
                    modifier = Modifier.testTag("sparks_earned_awesome_button")
                ) {
                    Text(s.awesomeBtn)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun QuickAppsScreen(
    initialQuery: String,
    initialCategory: String,
    appsState: UiState<List<SubmittedApp>>,
    onBackClick: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onOpenAddApp: () -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember { mutableStateOf(initialCategory.ifBlank { "All Apps" }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(
            title = s.quickAppsDiscoveryTitle,
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onOpenAddApp) {
                    Icon(Icons.Default.Add, contentDescription = s.addAppBtn)
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchByAppOrDev) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apps_search")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryFilterLabels.forEach { cat ->
                    val chipLabel = if (cat == "All Apps") s.allApps else s.appCategoryLabel(cat)
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(chipLabel) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            when (appsState) {
                is UiState.Loading -> LoadingStateView(s.loadingValidApps)
                is UiState.Error -> ErrorStateView(appsState.message)
                is UiState.Success -> {
                    val filtered = appsState.data.filter { app ->
                        val catMatch = category == "All Apps" || app.category.equals(category, ignoreCase = true)
                        val queryMatch = query.isBlank() ||
                            app.appName.contains(query, ignoreCase = true) ||
                            app.developerName.contains(query, ignoreCase = true) ||
                            app.packageName.contains(query, ignoreCase = true)
                        catMatch && queryMatch
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Apps,
                            title = s.noAppsFoundTitle,
                            subtitle = s.noAppsFoundSubtitle,
                            actionLabel = s.submitAppBtn,
                            onAction = onOpenAddApp
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(filtered, key = { it.id }) { app ->
                                AppListingCard(
                                    app = app,
                                    onViewDetails = { onOpenAppDetails(app.id) }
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
fun AppDetailScreen(
    currentUserId: String,
    currentUserName: String,
    packId: String = "",
    appState: UiState<SubmittedApp?>,
    feedbackState: UiState<List<TestingFeedback>>,
    myPacksState: UiState<List<TestingPack>>,
    allPackMembersState: UiState<List<PackMember>>,
    homeTestProgressMap: Map<String, HomeTestProgress> = emptyMap(),
    onBackClick: () -> Unit,
    onOpenDeveloperProfile: (String) -> Unit,
    onOpenReportIssue: (ReportTargetType, String) -> Unit,
    onOpenAppDetails: (appId: String, packId: String) -> Unit,
    onRecordInstall: suspend (SubmittedApp, String?) -> Result<Boolean>,
    onVerifyStep1Installed: (SubmittedApp) -> Boolean = { false },
    onStartStep2Session: (SubmittedApp) -> Boolean = { false },
    onRefreshStep2Timer: (SubmittedApp) -> Unit = {},
    onVerifyReviewScreenshot: (SubmittedApp, Uri) -> Unit = { _, _ -> },
    onCompleteStep3Review: (SubmittedApp) -> Unit = {},
    onCreatePackForApp: suspend (SubmittedApp, String) -> Result<String>,
    onPackCreated: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var showCreatePackDialog by remember { mutableStateOf(false) }
    var packTitleInput by remember { mutableStateOf("") }
    var packError by remember { mutableStateOf<String?>(null) }
    var creatingPack by remember { mutableStateOf(false) }
    var actionBanner by remember { mutableStateOf<String?>(null) }
    var recordingInstall by remember { mutableStateOf(false) }

    val myPacks = (myPacksState as? UiState.Success)?.data.orEmpty()
    val allMembers = (allPackMembersState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.appDetailsTitle, onBackClick = onBackClick)

        when (appState) {
            is UiState.Loading -> LoadingStateView(s.loadingAppDetails)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(appState.message) }
            is UiState.Success -> {
                val app = appState.data
                if (app == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Apps,
                            title = s.appNotFoundTitle,
                            subtitle = s.appNotFoundSubtitle
                        )
                    }
                } else {
                    val resolvedPack = remember(packId, myPacks, allMembers, app.id) {
                        if (packId.isNotBlank()) {
                            myPacks.firstOrNull { it.id == packId }
                        } else {
                            myPacks.firstOrNull { pack ->
                                pack.appId == app.id || allMembers.any { it.packId == pack.id && it.appId == app.id }
                            }
                        }
                    }
                    val activePackId = packId.ifBlank { resolvedPack?.id.orEmpty() }
                    val groupMembers = remember(activePackId, allMembers) {
                        if (activePackId.isNotBlank()) {
                            allMembers.filter { it.packId == activePackId }
                        } else {
                            emptyList()
                        }
                    }
                    val myMemberRecord = groupMembers.firstOrNull { it.userId == currentUserId }
                    val myInstalledIds = myMemberRecord?.installedAppIds?.toSet() ?: emptySet()
                    val otherMemberApps = groupMembers.filter { it.userId != currentUserId && it.appId.isNotBlank() }
                    val installedCount = otherMemberApps.count { it.appId in myInstalledIds }

                    val liveStatusPill = if (resolvedPack == null) {
                        s.statusPublished
                    } else {
                        s.packStatusLabel(PackStatus.fromString(resolvedPack.status))
                    }

                    val feedbacks = (feedbackState as? UiState.Success)?.data.orEmpty()

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (app.warningBannerMessage.isNotBlank()) {
                                item {
                                    Surface(
                                        color = RoseContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, RoseDanger),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = app.warningBannerMessage,
                                            color = RoseDanger,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            if (actionBanner != null) {
                                item {
                                    Surface(
                                        color = EmeraldContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = actionBanner.orEmpty(),
                                            color = EmeraldSuccess,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            // Gradient Header Card
                            item {
                                GradientBannerCard(colors = listOf(RoyalBlue, ElectricPurple, SoftCyan)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AppIconAvatar(
                                            appName = app.appName,
                                            iconBase64 = app.iconBase64,
                                            iconUrl = app.iconUrl,
                                            size = 68.dp,
                                            cornerRadius = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appName,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = s.byDeveloper(app.developerName),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.clickable { onOpenDeveloperProfile(app.ownerId) }
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                StatusBadge(
                                                    label = liveStatusPill,
                                                    containerColor = Color.White.copy(alpha = 0.22f),
                                                    contentColor = Color.White
                                                )
                                                StatusBadge(
                                                    label = s.appCategoryLabel(app.category),
                                                    containerColor = Color.White.copy(alpha = 0.16f),
                                                    contentColor = Color.White
                                                )
                                            }
                                            if (app.ownerVerifiedClean) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                VerifiedCleanDeveloperBadge()
                                            }
                                        }
                                    }
                                }
                            }

                            // Status Info Card (Setup Day / Nothing to show yet)
                            if (feedbacks.isEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = s.nothingToShowYet,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = s.setupDaySubtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // About this app Card
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text(
                                            text = s.aboutThisApp,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = app.description.ifBlank { s.noDescriptionProvided },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (app.description.isBlank()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (app.testingInstructions.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = String.format(s.testingNotesFormat, app.testingInstructions),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Test Account Credentials Card (when requiresTestLogin == true)
                            if (app.requiresTestLogin && (app.testLoginEmail.isNotBlank() || app.testLoginPassword.isNotBlank())) {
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
                                                text = s.testCredentialsTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (app.testLoginEmail.isNotBlank()) {
                                                CredentialCopyRow(
                                                    label = s.emailUsernameLabel,
                                                    value = app.testLoginEmail,
                                                    copyDesc = s.copy,
                                                    onCopy = {
                                                        clipboard.setText(AnnotatedString(app.testLoginEmail))
                                                        actionBanner = s.testEmailCopied
                                                    }
                                                )
                                            }
                                            if (app.testLoginPassword.isNotBlank()) {
                                                CredentialCopyRow(
                                                    label = s.passwordLabel,
                                                    value = app.testLoginPassword,
                                                    copyDesc = s.copy,
                                                    onCopy = {
                                                        clipboard.setText(AnnotatedString(app.testLoginPassword))
                                                        actionBanner = s.testPasswordCopied
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Mutual Install Checklist Card: "Installed by <User>"
                            if (otherMemberApps.isNotEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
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
                                                    text = String.format(s.installedByUserFormat, currentUserName),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "$installedCount/${otherMemberApps.size}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldSuccess
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            LinearProgressIndicator(
                                                progress = {
                                                    (installedCount.toFloat() / otherMemberApps.size.toFloat()).coerceIn(0f, 1f)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = EmeraldSuccess,
                                                trackColor = EmeraldContainer.copy(alpha = 0.5f)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                otherMemberApps.forEach { member ->
                                                    val isDone = member.appId in myInstalledIds
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                if (member.appId.isNotBlank()) {
                                                                    onOpenAppDetails(member.appId, activePackId)
                                                                }
                                                            }
                                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        AppIconAvatar(
                                                            appName = member.appName.ifBlank { member.displayName },
                                                            iconBase64 = member.appIconBase64,
                                                            iconUrl = member.appIconUrl,
                                                            size = 36.dp
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = member.appName.ifBlank { String.format(s.memberAppFallbackFormat, member.displayName) },
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = member.developerName.ifBlank { member.displayName },
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (isDone) {
                                                            Icon(
                                                                imageVector = Icons.Default.CheckCircle,
                                                                contentDescription = null,
                                                                tint = EmeraldSuccess,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.Schedule,
                                                                contentDescription = null,
                                                                tint = AmberWarning,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Secondary actions (Developer / Report / Open custom pack)
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenDeveloperProfile(app.ownerId) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.developerBtn)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenReportIssue(ReportTargetType.BROKEN_URL, app.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("report_broken_link_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.Flag, contentDescription = s.reportBtn, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.reportBtn)
                                    }
                                }
                            }

                            // Feedback section
                            item {
                                Text(
                                    text = s.volunteerFeedbackTitle,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }

                            when (feedbackState) {
                                is UiState.Loading -> item { LoadingStateView(s.loadingFeedback) }
                                is UiState.Error -> item { ErrorStateView(feedbackState.message) }
                                is UiState.Success -> {
                                    if (feedbacks.isEmpty()) {
                                        item {
                                            EmptyStateView(
                                                icon = Icons.Default.AutoAwesome,
                                                title = s.noFeedbackYetTitle,
                                                subtitle = s.noFeedbackYetSubtitle
                                            )
                                        }
                                    } else {
                                        items(feedbacks, key = { it.id }) { fb ->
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
                                                        Text(text = fb.authorName, style = MaterialTheme.typography.titleSmall)
                                                        StatusBadge(
                                                            label = String.format(s.dayNumberFormat, fb.dayNumber),
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(String.format(s.functionalityFormat, fb.functionalityNotes), style = MaterialTheme.typography.bodySmall)
                                                    Text(String.format(s.usabilityFormat, fb.usabilityFeedback), style = MaterialTheme.typography.bodySmall)
                                                    if (fb.bugsEncountered.isNotBlank()) {
                                                        Text(String.format(s.bugsFormat, fb.bugsEncountered), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                    if (fb.suggestions.isNotBlank()) {
                                                        Text(String.format(s.suggestionsFormat, fb.suggestions), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Sticky Bottom Verification / Play Store Bar
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 10.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activePackId.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { AppVerificationHelper.openPlayStore(context, app.playStoreUrl) },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.playStoreShort)
                                        }
                                        if (app.ownerId != currentUserId) {
                                            Button(
                                                enabled = !recordingInstall,
                                                onClick = {
                                                    if (!AppVerificationHelper.isPackageInstalled(context, app.packageName)) {
                                                        actionBanner = String.format(s.installForBlueTickWarningFormat, app.appName)
                                                        return@Button
                                                    }
                                                    recordingInstall = true
                                                    scope.launch {
                                                        val res = onRecordInstall(app, activePackId)
                                                        recordingInstall = false
                                                        res.onSuccess {
                                                            actionBanner = String.format(s.blueTickVerifiedBannerFormat, app.appName)
                                                        }.onFailure { err ->
                                                            actionBanner = friendlyFirestoreMessage(err, s.unableVerifyInstall)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .height(48.dp)
                                                    .testTag("open_play_store_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(if (app.id in myInstalledIds) s.blueTickBtn else s.verifyGroupInstallBtn)
                                            }
                                        }
                                    }
                                } else if (app.ownerId != currentUserId) {
                                    if (currentUserId in app.testedByUids) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { AppVerificationHelper.openPlayStore(context, app.playStoreUrl) },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(s.openPlayStore)
                                            }
                                            Button(
                                                onClick = {},
                                                enabled = false,
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(s.verifiedRewardBadge)
                                            }
                                        }
                                    } else {
                                        val progress = homeTestProgressMap[app.id] ?: HomeTestProgress()
                                        ThreeStepHomeVerificationSection(
                                            app = app,
                                            progress = progress,
                                            onVerifyStep1 = { onVerifyStep1Installed(app) },
                                            onStartStep2 = { onStartStep2Session(app) },
                                            onRefreshStep2Timer = { onRefreshStep2Timer(app) },
                                            onVerifyReviewScreenshot = { uri -> onVerifyReviewScreenshot(app, uri) },
                                            onCompleteStep3 = { onCompleteStep3Review(app) }
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { AppVerificationHelper.openPlayStore(context, app.playStoreUrl) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("open_play_store_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(s.openInPlayStore)
                                    }
                                }
                            }
                        }
                    }

                    if (showCreatePackDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!creatingPack) showCreatePackDialog = false },
                            title = { Text(extras.open16DevGroupTitle) },
                            text = {
                                Column {
                                    Text(
                                        text = extras.open16DevGroupDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = packTitleInput,
                                        onValueChange = { packTitleInput = it },
                                        label = { Text(extras.groupTitleLabel) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (packError != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = packError.orEmpty(),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !creatingPack && packTitleInput.trim().length >= 3,
                                    onClick = {
                                        creatingPack = true
                                        packError = null
                                        scope.launch {
                                            val result = onCreatePackForApp(app, packTitleInput)
                                            creatingPack = false
                                            result.onSuccess { newPackId ->
                                                showCreatePackDialog = false
                                                onPackCreated(newPackId)
                                            }.onFailure { err ->
                                                packError = friendlyFirestoreMessage(err, extras.failedCreateGroup)
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (creatingPack) extras.creatingLabel else extras.createGroupBtn)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showCreatePackDialog = false }) {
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
private fun CredentialCopyRow(
    label: String,
    value: String,
    copyDesc: String,
    onCopy: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = copyDesc,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ThreeStepHomeVerificationSection(
    app: SubmittedApp,
    progress: HomeTestProgress,
    onVerifyStep1: () -> Boolean,
    onStartStep2: () -> Boolean,
    onRefreshStep2Timer: () -> Unit,
    onVerifyReviewScreenshot: (Uri) -> Unit,
    onCompleteStep3: () -> Unit
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onVerifyReviewScreenshot(uri)
        }
    }

    LaunchedEffect(app.id, progress.activeSessionStartedAtMillis, progress.step2Completed) {
        if (progress.activeSessionStartedAtMillis != null && !progress.step2Completed) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                onRefreshStep2Timer()
                delay(1000L)
            }
        } else {
            nowMillis = System.currentTimeMillis()
        }
    }

    val elapsedSeconds = progress.currentSeconds(nowMillis)
    val requiredSeconds = AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED
    val remainingSeconds = (requiredSeconds - elapsedSeconds).coerceAtLeast(0)
    val step2Ready = progress.step2Completed || elapsedSeconds >= requiredSeconds

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = s.threeStepHeader,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Step 1: Install the app
        Text(
            text = s.step1InstallTitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { AppVerificationHelper.openPlayStore(context, app.playStoreUrl) },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.openInPlayStore, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = { onVerifyStep1() },
                colors = if (progress.step1Installed) {
                    ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("verify_install_step1_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (progress.step1Installed) s.appInstalledBadge else s.verifyInstallBtn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Step 2: Use for at least 30 seconds
        Text(
            text = s.step2Use30sTitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Button(
            onClick = { onStartStep2() },
            enabled = progress.step1Installed,
            colors = if (step2Ready) {
                ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
            } else {
                ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("open_test_30s_step2_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = when {
                    step2Ready -> s.used30sBadge
                    progress.activeSessionStartedAtMillis != null ->
                        String.format(s.activeSecondsLeftFormat, remainingSeconds)
                    else -> s.openAppBtn
                }
            )
        }

        if (progress.step1Installed && !step2Ready) {
            LinearProgressIndicator(
                progress = { (elapsedSeconds.toFloat() / requiredSeconds.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        // Step 3: Leave a review (strictly neutral Google Play policy prompt) + Zero-Upload On-Device Screenshot OCR
        Text(
            text = s.step3ReviewTitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { AppVerificationHelper.openPlayStore(context, app.playStoreUrl) },
                enabled = step2Ready,
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.leaveHonestReviewBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    screenshotPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = step2Ready && !progress.isVerifyingScreenshot && !progress.isSubmitting,
                modifier = Modifier
                    .weight(1.1f)
                    .height(46.dp)
                    .testTag("verify_review_screenshot_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (progress.isVerifyingScreenshot) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(extras.step3ScreenshotVerifying, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    if (progress.verifiedReviewHash.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(extras.step3PickScreenshotBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (progress.verifiedReviewHash.isNotBlank()) {
            Text(
                text = String.format(extras.step3ScreenshotVerifiedFormat, progress.verifiedReviewHash.take(10)),
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldSuccess,
                fontWeight = FontWeight.SemiBold
            )
        } else if (step2Ready) {
            Text(
                text = extras.reviewScreenshotRequiredHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = { onCompleteStep3() },
            enabled = step2Ready && progress.verifiedReviewHash.isNotBlank() && !progress.isVerifyingScreenshot && !progress.isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("quick_app_test_now_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (progress.isSubmitting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(s.claim20SparksBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!progress.errorMessage.isNullOrBlank()) {
            Text(
                text = progress.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}



