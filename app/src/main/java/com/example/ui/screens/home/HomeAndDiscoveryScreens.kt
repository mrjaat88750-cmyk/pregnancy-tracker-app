package com.example.ui.screens.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.AppNotification
import com.example.data.model.DailyCheckIn
import com.example.data.model.ReportTargetType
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
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OnCyanContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftCyan
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch

private val categoryFilterLabels = listOf(
    "All Apps",
    AppCategory.GAMES.displayName,
    AppCategory.EDUCATION.displayName,
    AppCategory.TOOLS.displayName,
    AppCategory.PRODUCTIVITY.displayName,
    AppCategory.ENTERTAINMENT.displayName
)

@Composable
fun HomeScreen(
    currentUserId: String,
    userAccount: UserAccount,
    publishedAppsState: UiState<List<SubmittedApp>>,
    availablePacksState: UiState<List<TestingPack>>,
    notificationsState: UiState<List<AppNotification>>,
    checkInsState: UiState<List<DailyCheckIn>>,
    onOpenNotifications: () -> Unit,
    onOpenSparks: () -> Unit,
    onOpenTrustScore: () -> Unit,
    onOpenQuickApps: (initialQuery: String, initialCategory: String) -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onOpenPackDetails: (String) -> Unit,
    onOpenAllPacks: () -> Unit,
    onOpenAddApp: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenTestingReport: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All Apps") }

    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.readFlag } ?: 0
    val recentCheckIns = (checkInsState as? UiState.Success)?.data.orEmpty()
    val dailyGoalProgress = (recentCheckIns.size.coerceAtMost(14) / 14f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProfile() }
                ) {
                    UserAvatar(
                        displayName = userAccount.displayName,
                        avatarUrl = userAccount.avatarUrl,
                        size = 48.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Welcome back,",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = userAccount.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                            contentDescription = "Notifications"
                        )
                    }
                }
            }
        }

        // Gradient Sparks & Trust Score Hero Card
        item {
            GradientBannerCard(colors = listOf(RoyalBlue, ElectricPurple, SoftCyan)) {
                Text(
                    text = "TestCircle Community Pulse",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenSparks() }
                            .testTag("home_sparks_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Sparks",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sparks",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${userAccount.sparksBalance}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Virtual points • View history",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTrustScore() }
                            .testTag("home_trust_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Trust Score",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Trust Score",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${userAccount.trustScore}/100",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = TrustLevel.fromString(userAccount.trustLevel).label,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTestingReport() }
                        .testTag("home_daily_progress_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily Activity Progress",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${userAccount.totalCheckInsCount} total check-ins",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { dailyGoalProgress.coerceAtLeast(0.05f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f)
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
                placeholder = { Text("Search Android apps or developers...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        TextButton(onClick = { onOpenQuickApps(searchQuery, selectedCategory) }) {
                            Text("Explore")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Category Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryFilterLabels.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        modifier = Modifier.testTag("home_filter_$category")
                    )
                }
            }
        }

        // Quick Apps Section
        item {
            SectionHeader(
                title = "Quick Apps",
                actionLabel = "See All",
                onAction = { onOpenQuickApps(searchQuery, selectedCategory) }
            )
        }

        item {
            when (publishedAppsState) {
                is UiState.Loading -> LoadingStateView("Loading community apps...")
                is UiState.Error -> ErrorStateView(publishedAppsState.message)
                is UiState.Success -> {
                    val filtered = publishedAppsState.data.filter { app ->
                        val catMatch = selectedCategory == "All Apps" || app.category.equals(selectedCategory, ignoreCase = true)
                        val queryMatch = searchQuery.isBlank() ||
                            app.appName.contains(searchQuery, ignoreCase = true) ||
                            app.developerName.contains(searchQuery, ignoreCase = true)
                        catMatch && queryMatch
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Apps,
                            title = "No matching apps yet",
                            subtitle = "Be the first developer to publish a valid Android app for volunteer testing.",
                            actionLabel = "Add Your App",
                            onAction = onOpenAddApp
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(filtered.take(6), key = { it.id }) { app ->
                                Card(
                                    modifier = Modifier
                                        .width(240.dp)
                                        .clickable { onOpenAppDetails(app.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, size = 44.dp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.developerName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        StatusBadge(
                                            label = app.category,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = app.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Available Testing Packs
        item {
            SectionHeader(
                title = "Available Testing Packs",
                actionLabel = "Browse Packs",
                onAction = onOpenAllPacks
            )
        }

        when (availablePacksState) {
            is UiState.Loading -> item { LoadingStateView("Loading Testing Packs...") }
            is UiState.Error -> item { ErrorStateView(availablePacksState.message) }
            is UiState.Success -> {
                val packs = availablePacksState.data.filter { pack ->
                    selectedCategory == "All Apps" || pack.appCategory.equals(selectedCategory, ignoreCase = true)
                }
                if (packs.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Default.Groups,
                            title = "No active Testing Packs",
                            subtitle = "Publish an app and open a 12-tester, 14-day Testing Pack from App Details."
                        )
                    }
                } else {
                    items(packs.take(3), key = { it.id }) { pack ->
                        TestingPackCard(
                            pack = pack,
                            currentUserId = currentUserId,
                            onOpenPack = { onOpenPackDetails(pack.id) }
                        )
                    }
                }
            }
        }

        // Recommended Developer Apps
        if (publishedAppsState is UiState.Success && publishedAppsState.data.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recommended Developer Apps",
                    actionLabel = "Quick Apps",
                    onAction = { onOpenQuickApps(searchQuery, selectedCategory) }
                )
            }
            val recommended = publishedAppsState.data.filter { app ->
                selectedCategory == "All Apps" || app.category.equals(selectedCategory, ignoreCase = true)
            }.take(4)
            items(recommended, key = { "rec_${it.id}" }) { app ->
                AppListingCard(
                    app = app,
                    onViewDetails = { onOpenAppDetails(app.id) }
                )
            }
        }

        // Recent Community Activity
        item {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = "Report",
                onAction = onOpenTestingReport
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (recentCheckIns.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.AutoAwesome,
                    title = "Start Your First 14-Day Cycle",
                    subtitle = "Join a Testing Pack and complete daily check-ins to track your testing streak here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentCheckIns.take(3).forEach { checkIn ->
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "D${checkIn.dayNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Day ${checkIn.dayNumber} Check-in Verified",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = checkIn.functionalityNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = DateTimeUtils.formatDate(checkIn.createdAt),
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
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember { mutableStateOf(initialCategory.ifBlank { "All Apps" }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(
            title = "Quick Apps Discovery",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onOpenAddApp) {
                    Icon(Icons.Default.Add, contentDescription = "Add App")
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
                placeholder = { Text("Search by app name or developer...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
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
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            when (appsState) {
                is UiState.Loading -> LoadingStateView("Loading valid apps...")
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
                            title = "No Apps Found",
                            subtitle = "Try another search query or publish your own Android app for community testing.",
                            actionLabel = "Submit App",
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
    appState: UiState<SubmittedApp?>,
    feedbackState: UiState<List<TestingFeedback>>,
    onBackClick: () -> Unit,
    onOpenDeveloperProfile: (String) -> Unit,
    onOpenReportIssue: (ReportTargetType, String) -> Unit,
    onCreatePackForApp: suspend (SubmittedApp, String) -> Result<String>,
    onPackCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreatePackDialog by remember { mutableStateOf(false) }
    var packTitleInput by remember { mutableStateOf("") }
    var packError by remember { mutableStateOf<String?>(null) }
    var creatingPack by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "App Details", onBackClick = onBackClick)

        when (appState) {
            is UiState.Loading -> LoadingStateView("Loading app details...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(appState.message) }
            is UiState.Success -> {
                val app = appState.data
                if (app == null) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Apps,
                            title = "App Not Found",
                            subtitle = "This app listing may have been removed by its developer."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, size = 68.dp)
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = app.appName, style = MaterialTheme.typography.headlineSmall)
                                            Text(
                                                text = "by ${app.developerName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.clickable { onOpenDeveloperProfile(app.ownerId) }
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                StatusBadge(
                                                    label = app.category,
                                                    containerColor = CyanContainer,
                                                    contentColor = OnCyanContainer
                                                )
                                                StatusBadge(
                                                    label = "${app.volunteersCount} volunteers",
                                                    containerColor = EmeraldContainer,
                                                    contentColor = EmeraldSuccess
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = app.description,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(app.playStoreUrl))
                                                    context.startActivity(intent)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("open_play_store_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Google Play")
                                        }

                                        OutlinedButton(
                                            onClick = { onOpenDeveloperProfile(app.ownerId) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Developer")
                                        }
                                    }
                                }
                            }
                        }

                        // Testing Instructions
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = "Testing Instructions",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = app.testingInstructions,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (app.testingContact.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Support / Testing Note: ${app.testingContact}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Open a Testing Pack + Report Broken Link
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        packTitleInput = "${app.appName} 14-Day Pack"
                                        packError = null
                                        showCreatePackDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_testing_pack_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Testing Pack")
                                }

                                OutlinedButton(
                                    onClick = { onOpenReportIssue(ReportTargetType.BROKEN_URL, app.id) },
                                    modifier = Modifier.testTag("report_broken_link_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Flag, contentDescription = "Report broken link", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Report")
                                }
                            }
                        }

                        // Feedback section
                        item {
                            Text(
                                text = "Volunteer Testing Feedback",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        when (feedbackState) {
                            is UiState.Loading -> item { LoadingStateView("Loading feedback...") }
                            is UiState.Error -> item { ErrorStateView(feedbackState.message) }
                            is UiState.Success -> {
                                if (feedbackState.data.isEmpty()) {
                                    item {
                                        EmptyStateView(
                                            icon = Icons.Default.AutoAwesome,
                                            title = "No Feedback Yet",
                                            subtitle = "Join a Testing Pack for this app and share constructive daily usability and bug notes."
                                        )
                                    }
                                } else {
                                    items(feedbackState.data, key = { it.id }) { fb ->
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
                                                        label = "Day ${fb.dayNumber}",
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text("Functionality: ${fb.functionalityNotes}", style = MaterialTheme.typography.bodySmall)
                                                Text("Usability: ${fb.usabilityFeedback}", style = MaterialTheme.typography.bodySmall)
                                                if (fb.bugsEncountered.isNotBlank()) {
                                                    Text("Bugs: ${fb.bugsEncountered}", style = MaterialTheme.typography.bodySmall)
                                                }
                                                if (fb.suggestions.isNotBlank()) {
                                                    Text("Suggestions: ${fb.suggestions}", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showCreatePackDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!creatingPack) showCreatePackDialog = false },
                            title = { Text("Open 12-Tester Testing Pack") },
                            text = {
                                Column {
                                    Text(
                                        text = "A Testing Pack opens for volunteer registration and begins its 14-day period once 12 eligible testers join. Participation does not guarantee Play Store approval.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = packTitleInput,
                                        onValueChange = { packTitleInput = it },
                                        label = { Text("Pack Title") },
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
                                            result.onSuccess { packId ->
                                                showCreatePackDialog = false
                                                onPackCreated(packId)
                                            }.onFailure { err ->
                                                packError = friendlyFirestoreMessage(err, "Failed to open Testing Pack.")
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (creatingPack) "Creating..." else "Open Pack")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showCreatePackDialog = false }) {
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
