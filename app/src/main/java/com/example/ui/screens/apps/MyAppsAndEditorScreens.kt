package com.example.ui.screens.apps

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.AppStatus
import com.example.data.model.ListingPlan
import com.example.data.model.PackStatus
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingPack
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.i18n.LocalizedExtras
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.viewmodel.UiState
import com.example.util.AppVerificationHelper
import com.example.util.Validators
import kotlinx.coroutines.launch

private fun localizedPlanTitle(s: AppStrings, extras: LocalizedExtras, rawPlan: String): String =
    when (ListingPlan.fromString(rawPlan)) {
        ListingPlan.BASIC -> s.basicPlanTitle
        ListingPlan.PREMIUM -> s.premiumPlanTitle
        ListingPlan.FREE -> extras.freePlanName
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAppsScreen(
    userSparksBalance: Int,
    userEmail: String = "",
    myAppsState: UiState<List<SubmittedApp>>,
    myPacksState: UiState<List<TestingPack>>,
    onAddApp: () -> Unit,
    onEditApp: (String) -> Unit,
    onDeleteApp: (String) -> Unit,
    onViewDetails: (String) -> Unit,
    onListAppFreePlan: suspend (SubmittedApp) -> Result<Unit>
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDeleteApp by remember { mutableStateOf<SubmittedApp?>(null) }
    var managedApp by remember { mutableStateOf<SubmittedApp?>(null) }
    var planTargetApp by remember { mutableStateOf<SubmittedApp?>(null) }
    var listingBusy by remember { mutableStateOf(false) }
    var planError by remember { mutableStateOf<String?>(null) }

    val appsList = (myAppsState as? UiState.Success)?.data.orEmpty()
    val myPacks = (myPacksState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddApp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("my_apps_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.addYourAppBtn)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            TestCircleTopBar(
                title = s.myAppsTitle,
                actions = {
                    if (myAppsState is UiState.Success) {
                        StatusBadge(
                            label = s.appsCountBadge(appsList.size),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                    TextButton(onClick = onAddApp, modifier = Modifier.testTag("my_apps_add_button")) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.addAppBtn)
                    }
                }
            )

            when (myAppsState) {
                is UiState.Loading -> LoadingStateView(s.loadingYourApps)
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(myAppsState.message) }
                is UiState.Success -> {
                    if (appsList.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.Apps,
                                title = s.noAppsAddedTitle,
                                subtitle = s.noAppsAddedSubtitle,
                                actionLabel = s.addYourAppBtn,
                                onAction = onAddApp
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(appsList, key = { it.id }) { app ->
                                val status = AppStatus.fromString(app.status)
                                val isListed = status.isListed()
                                val testerCount = app.testedByUids.size.coerceAtLeast(app.volunteersCount)
                                val targetTesters = app.targetTesters.coerceAtLeast(1)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { managedApp = app }
                                        .testTag("my_app_card_${app.id}"),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, iconUrl = app.iconUrl, size = 56.dp)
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
                                                    text = app.developerName.ifBlank { app.packageName },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            StatusBadge(
                                                label = if (isListed) s.listedBadge else s.notListedBadge,
                                                containerColor = if (isListed) EmeraldContainer else AmberContainer,
                                                contentColor = if (isListed) EmeraldSuccess else AmberWarning
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = String.format(
                                                    s.testersPlanFormat,
                                                    testerCount,
                                                    targetTesters,
                                                    localizedPlanTitle(s, extras, app.listingPlan)
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isListed && app.expiresAt != null) {
                                                Text(
                                                    text = s.formatExpiryCountdown(app.expiresAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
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
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (!isListed) {
                                                Button(
                                                    onClick = {
                                                        planError = null
                                                        planTargetApp = app
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("list_quick_apps_${app.id}"),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(s.listAppBtn)
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { onViewDetails(app.id) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("details_app_${app.id}"),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text(s.detailsBtn)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { managedApp = app },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("manage_app_${app.id}"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(s.manageBtn)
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
    }

    // App Management Bottom Sheet
    managedApp?.let { app ->
        val isListed = AppStatus.fromString(app.status).isListed()
        val testerCount = app.testedByUids.size.coerceAtLeast(app.volunteersCount)
        val targetTesters = app.targetTesters.coerceAtLeast(1)
        val matchedPack = myPacks.firstOrNull { it.appId == app.id }
        val queueStatusLabel = if (matchedPack != null) {
            s.packStatusLabel(PackStatus.fromString(matchedPack.status))
        } else {
            s.notInQueue
        }

        ModalBottomSheet(
            onDismissRequest = { managedApp = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, iconUrl = app.iconUrl, size = 56.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.byDeveloper(app.developerName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        label = if (isListed) s.listedBadge else s.notListedBadge,
                        containerColor = if (isListed) EmeraldContainer else AmberContainer,
                        contentColor = if (isListed) EmeraldSuccess else AmberWarning
                    )
                }

                // Live Firestore App Stats Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppStatRow(s.queueStatusLabel, queueStatusLabel)
                        HorizontalDivider()
                        AppStatRow(s.testersLabel, "$testerCount/$targetTesters")
                        HorizontalDivider()
                        AppStatRow(s.planLabel, localizedPlanTitle(s, extras, app.listingPlan))
                        HorizontalDivider()
                        AppStatRow(
                            s.listingStatusLabel,
                            if (isListed && app.expiresAt != null) {
                                "${s.listedBadge} (${s.formatExpiryCountdown(app.expiresAt)})"
                            } else if (isListed) {
                                s.listedBadge
                            } else {
                                s.notListedBadge
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        managedApp = null
                        planError = null
                        planTargetApp = app
                    },
                    enabled = !isListed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sheet_list_quick_apps"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isListed) s.listedInQuickApps else s.listInQuickApps)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(app.playStoreUrl))
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_open_link"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.openLinkBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            managedApp = null
                            onEditApp(app.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_edit_app"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.editAppBtn)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            managedApp = null
                            onViewDetails(app.id)
                        }
                    ) {
                        Text(s.viewFullDetailsBtn)
                    }
                    TextButton(
                        onClick = {
                            managedApp = null
                            pendingDeleteApp = app
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("sheet_delete_app")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.deleteAppBtn)
                    }
                }
            }
        }
    }

    // Choose a Plan Modal Sheet
    planTargetApp?.let { target ->
        val isAdmin = AppVerificationHelper.isAdminEmail(userEmail)
        val listingCost = AppVerificationHelper.HOME_LISTING_COINS_COST
        val canAffordHomeListing = isAdmin || userSparksBalance >= listingCost
        ModalBottomSheet(
            onDismissRequest = { if (!listingBusy) planTargetApp = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.listOnHomeTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(s.publishForTestersFormat, target.appName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = s.coinsLabel, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = s.coinsDisplay(userSparksBalance, userEmail),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Standard 220-Coin Plan Card (Admin Free)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.twelveTesterListing, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                label = if (isAdmin) s.adminFreeBadge else String.format(s.coinsCostBadgeFormat, listingCost),
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldSuccess
                            )
                        }
                        PlanFeatureLine(s.planFeature1)
                        PlanFeatureLine(s.planFeature2)
                        PlanFeatureLine(s.planFeature3)
                        PlanFeatureLine(s.planFeature4)
                        if (!canAffordHomeListing) {
                            Text(
                                text = String.format(s.needCoinsHintFormat, listingCost),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (planError != null) {
                            Text(
                                text = planError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                planError = null
                                listingBusy = true
                                scope.launch {
                                    val res = onListAppFreePlan(target)
                                    listingBusy = false
                                    res.onSuccess {
                                        planTargetApp = null
                                    }.onFailure { err ->
                                        planError = friendlyFirestoreMessage(err, s.errorGeneric)
                                    }
                                }
                            },
                            enabled = canAffordHomeListing && !listingBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("plan_select_free_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (listingBusy) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    if (isAdmin) s.listOnHomeAdminBtn
                                    else String.format(s.listOnHomeCostBtnFormat, listingCost)
                                )
                            }
                        }
                    }
                }

                // BASIC Plan Card (Coming Soon — zero fake payments)
                ComingSoonPlanCard(
                    title = s.basicPlanTitle,
                    priceLabel = "₹399",
                    comingSoonLabel = s.comingSoonBadge,
                    features = s.basicPlanFeatures
                )

                // PREMIUM Plan Card (Coming Soon — zero fake payments)
                ComingSoonPlanCard(
                    title = s.premiumPlanTitle,
                    priceLabel = "₹599",
                    comingSoonLabel = s.comingSoonBadge,
                    features = s.premiumPlanFeatures
                )
            }
        }
    }

    pendingDeleteApp?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteApp = null },
            title = { Text(String.format(s.deleteAppTitleFormat, target.appName)) },
            text = { Text(s.deleteAppBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApp(target.id)
                        pendingDeleteApp = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteApp = null }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun AppStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PlanFeatureLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = EmeraldSuccess,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ComingSoonPlanCard(
    title: String,
    priceLabel: String,
    comingSoonLabel: String,
    features: List<String>
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$title • $priceLabel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                StatusBadge(
                    label = comingSoonLabel,
                    containerColor = AmberContainer,
                    contentColor = AmberWarning
                )
            }
            features.forEach { feature ->
                Text(
                    text = "• $feature",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(comingSoonLabel)
            }
        }
    }
}

@Composable
fun AddEditAppScreen(
    existingApp: SubmittedApp?,
    defaultDeveloperName: String,
    onBackClick: () -> Unit,
    onSaveApp: suspend (
        appName: String,
        developerName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        category: AppCategory,
        testingInstructions: String,
        testingContact: String,
        iconBase64: String,
        iconUrl: String,
        status: AppStatus,
        requiresTestLogin: Boolean,
        testLoginEmail: String,
        testLoginPassword: String,
        playConsoleSetupCompleted: Boolean
    ) -> Result<String>
) {
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = existingApp != null

    var appName by remember(existingApp?.id) { mutableStateOf(existingApp?.appName ?: "") }
    var developerName by remember(existingApp?.id) { mutableStateOf(existingApp?.developerName ?: defaultDeveloperName) }
    var playStoreUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.playStoreUrl ?: "") }
    var description by remember(existingApp?.id) { mutableStateOf(existingApp?.description?.take(300) ?: "") }
    var category by remember(existingApp?.id) {
        mutableStateOf(AppCategory.fromString(existingApp?.category ?: AppCategory.TOOLS.displayName))
    }
    var iconBase64 by remember(existingApp?.id) { mutableStateOf(existingApp?.iconBase64 ?: "") }
    var iconUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.iconUrl ?: "") }
    var isFetchingIcon by remember { mutableStateOf(false) }
    var iconStatusMessage by remember { mutableStateOf<String?>(null) }
    var requiresTestLogin by remember(existingApp?.id) { mutableStateOf(existingApp?.requiresTestLogin ?: false) }
    var testLoginEmail by remember(existingApp?.id) { mutableStateOf(existingApp?.testLoginEmail ?: "") }
    var testLoginPassword by remember(existingApp?.id) { mutableStateOf(existingApp?.testLoginPassword ?: "") }
    var playConsoleCompleted by remember(existingApp?.id) {
        mutableStateOf(existingApp?.playConsoleSetupCompleted ?: true)
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val tutorialUrl = context.getString(com.example.R.string.play_console_tutorial_url)
    val isUrlNonEmpty = playStoreUrl.trim().isNotEmpty()
    val isUrlValid = Validators.isValidPlayStoreUrl(playStoreUrl)
    val isFormValid = appName.trim().length in 2..60 &&
        developerName.trim().length in 2..60 &&
        isUrlValid &&
        (!requiresTestLogin || (testLoginEmail.trim().isNotBlank() && testLoginPassword.trim().isNotBlank()))

    androidx.compose.runtime.LaunchedEffect(playStoreUrl) {
        if (isUrlValid && iconBase64.isBlank() && iconUrl.isBlank()) {
            kotlinx.coroutines.delay(650L)
            isFetchingIcon = true
            com.example.util.PlayStoreMetadataHelper.fetchIconUrl(playStoreUrl)
                .onSuccess { fetchedUrl ->
                    iconUrl = fetchedUrl
                    iconStatusMessage = extras.playIconFetchedMsg
                }
            isFetchingIcon = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            Validators.validateAndEncodeAppIcon(context, uri)
                .onSuccess { encoded ->
                    iconBase64 = encoded
                    iconUrl = ""
                    iconStatusMessage = null
                    errorMessage = null
                }
                .onFailure { err ->
                    errorMessage = err.localizedMessage ?: s.errorGeneric
                }
        }
    }

    fun submitApp() {
        if (!isFormValid) {
            errorMessage = when {
                appName.trim().length !in 2..60 -> s.formErrAppName
                developerName.trim().length !in 2..60 -> s.formErrDevName
                !isUrlValid -> s.formErrPlayUrl
                requiresTestLogin && (testLoginEmail.trim().isBlank() || testLoginPassword.trim().isBlank()) ->
                    s.formErrLoginCreds
                else -> s.formErrRequired
            }
            return
        }
        errorMessage = null
        isSaving = true
        val derivedPackage = existingApp?.packageName?.takeIf { it.isNotBlank() }
            ?: Validators.extractPackageNameFromUrl(playStoreUrl, appName)
        val preservedStatus = existingApp?.let { AppStatus.fromString(it.status) } ?: AppStatus.NOT_LISTED
        scope.launch {
            val result = onSaveApp(
                appName,
                developerName,
                derivedPackage,
                playStoreUrl,
                description,
                category,
                existingApp?.testingInstructions ?: "",
                existingApp?.testingContact ?: "",
                iconBase64,
                iconUrl,
                preservedStatus,
                requiresTestLogin,
                testLoginEmail,
                testLoginPassword,
                playConsoleCompleted
            )
            isSaving = false
            result.onSuccess { onBackClick() }
                .onFailure { err ->
                    errorMessage = friendlyFirestoreMessage(err, s.errorGeneric)
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(
            title = if (isEdit) s.editAppTitle else s.addAppLibraryTitle,
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Row: Square '+' App Icon Picker + App Name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("upload_icon_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (iconBase64.isNotBlank() || iconUrl.isNotBlank()) {
                                AppIconAvatar(
                                    appName = appName.ifBlank { s.appNameLabel },
                                    iconBase64 = iconBase64,
                                    iconUrl = iconUrl,
                                    size = 64.dp,
                                    cornerRadius = 16.dp
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = s.iconLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = s.iconLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = appName,
                        onValueChange = { if (it.length <= 60) appName = it },
                        label = { Text(s.appNameLabel) },
                        placeholder = { Text(s.appNameHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_name_input")
                    )
                }

                // Developer Name
                OutlinedTextField(
                    value = developerName,
                    onValueChange = { if (it.length <= 60) developerName = it },
                    label = { Text(s.developerNameLabel) },
                    placeholder = { Text(s.developerNameHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("developer_name_input")
                )

                // Play Store URL with live validation
                OutlinedTextField(
                    value = playStoreUrl,
                    onValueChange = { if (it.length <= 300) playStoreUrl = it },
                    label = { Text(s.playStoreUrlLabel) },
                    placeholder = { Text(s.playStoreUrlHint) },
                    isError = isUrlNonEmpty && !isUrlValid,
                    supportingText = {
                        when {
                            isUrlNonEmpty && !isUrlValid -> Text(s.playStoreUrlError)
                            isUrlValid -> Text(String.format(s.playStoreUrlValidFormat, Validators.extractPackageNameFromUrl(playStoreUrl, appName)))
                            else -> Text(s.playStoreUrlHelper)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_url_input")
                )

                // Zero-cloud-storage Play Store Icon Fetcher & < 4 KB WebP hint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = isUrlValid && !isFetchingIcon,
                        onClick = {
                            scope.launch {
                                isFetchingIcon = true
                                iconStatusMessage = null
                                com.example.util.PlayStoreMetadataHelper.fetchIconUrl(playStoreUrl)
                                    .onSuccess { fetchedUrl ->
                                        iconUrl = fetchedUrl
                                        iconBase64 = ""
                                        iconStatusMessage = extras.playIconFetchedMsg
                                    }
                                    .onFailure {
                                        iconStatusMessage = extras.playIconFetchFailed
                                    }
                                isFetchingIcon = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("fetch_play_icon_button")
                    ) {
                        if (isFetchingIcon) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(extras.fetchingPlayIconLabel)
                        } else {
                            Text(extras.fetchPlayIconBtn)
                        }
                    }
                    Text(
                        text = iconStatusMessage ?: extras.iconSize4KbNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (iconUrl.isNotBlank()) com.example.ui.theme.EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(s.appCategoryLabel(cat.displayName)) }
                        )
                    }
                }

                // Description (optional) with live 0/300 counter
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text(s.descriptionLabel) },
                    placeholder = { Text(s.descriptionPlaceholder) },
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text("${description.length}/300")
                        }
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_description_input")
                )

                // Test Login Checkbox + Expandable Credentials
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = requiresTestLogin,
                                onCheckedChange = { requiresTestLogin = it },
                                modifier = Modifier.testTag("requires_test_login_checkbox")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.requiresLoginTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = s.requiresLoginSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (requiresTestLogin) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = testLoginEmail,
                                onValueChange = { if (it.length <= 160) testLoginEmail = it },
                                label = { Text(s.testEmailLabel) },
                                placeholder = { Text("tester@example.com") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_login_email_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = testLoginPassword,
                                onValueChange = { if (it.length <= 120) testLoginPassword = it },
                                label = { Text(s.testPasswordLabel) },
                                placeholder = { Text(s.testPasswordHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_login_password_input")
                            )
                        }
                    }
                }

                // Red "Watch Tutorial — Console setup guide" banner card
                Surface(
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(tutorialUrl)
                            )
                            context.startActivity(intent)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = com.example.ui.theme.RoseDanger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watch_tutorial_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.PlayCircle,
                            contentDescription = s.watchTutorialBannerTitle,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.watchTutorialBannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            Text(
                                text = s.watchTutorialBannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Mandatory Play Console Setup Checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = playConsoleCompleted,
                        onCheckedChange = { playConsoleCompleted = it },
                        modifier = Modifier.testTag("play_console_setup_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.playConsoleSetupCheckbox,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Primary "Add App" Button
                Button(
                    onClick = { submitApp() },
                    enabled = isFormValid && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_app_submit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (isEdit) s.saveChangesBtn else s.addAppSubmitBtn)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}


