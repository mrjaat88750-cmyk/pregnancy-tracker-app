package com.example.ui.screens.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.AppStatus
import com.example.data.model.SubmittedApp
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.UiState
import com.example.util.Validators
import kotlinx.coroutines.launch

@Composable
fun MyAppsScreen(
    myAppsState: UiState<List<SubmittedApp>>,
    onAddApp: () -> Unit,
    onEditApp: (String) -> Unit,
    onDeleteApp: (String) -> Unit,
    onViewDetails: (String) -> Unit
) {
    var pendingDeleteApp by remember { mutableStateOf<SubmittedApp?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddApp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("my_apps_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Your App")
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
                title = "My Submitted Apps",
                actions = {
                    TextButton(onClick = onAddApp, modifier = Modifier.testTag("my_apps_add_button")) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add App")
                    }
                }
            )

            when (myAppsState) {
                is UiState.Loading -> LoadingStateView("Loading your apps...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(myAppsState.message) }
                is UiState.Success -> {
                    val apps = myAppsState.data
                    if (apps.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.Apps,
                                title = "No Apps Submitted Yet",
                                subtitle = "Submit your Android app with a valid Google Play URL and clear testing instructions to recruit genuine volunteer testers.",
                                actionLabel = "Add Your App",
                                onAction = onAddApp
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(apps, key = { it.id }) { app ->
                                val isPublished = app.status == AppStatus.PUBLISHED.name
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppIconAvatar(appName = app.appName, iconBase64 = app.iconBase64, size = 56.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            StatusBadge(
                                                label = if (isPublished) "Published" else "Draft",
                                                containerColor = if (isPublished) EmeraldContainer else AmberContainer,
                                                contentColor = if (isPublished) EmeraldSuccess else AmberWarning
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "${app.volunteersCount} volunteers • ${app.testingActivityCount} testing check-ins",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onEditApp(app.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("edit_app_${app.id}"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit")
                                            }
                                            Button(
                                                onClick = { onViewDetails(app.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("details_app_${app.id}"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Details")
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteApp = app },
                                                modifier = Modifier.testTag("delete_app_${app.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete app",
                                                    tint = MaterialTheme.colorScheme.error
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
    }

    pendingDeleteApp?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteApp = null },
            title = { Text("Delete ${target.appName}?") },
            text = { Text("This removes your app listing permanently from TestCircle.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApp(target.id)
                        pendingDeleteApp = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteApp = null }) {
                    Text("Cancel")
                }
            }
        )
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
        status: AppStatus
    ) -> Result<String>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = existingApp != null

    var appName by remember(existingApp?.id) { mutableStateOf(existingApp?.appName ?: "") }
    var developerName by remember(existingApp?.id) { mutableStateOf(existingApp?.developerName ?: defaultDeveloperName) }
    var packageName by remember(existingApp?.id) { mutableStateOf(existingApp?.packageName ?: "") }
    var playStoreUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.playStoreUrl ?: "") }
    var description by remember(existingApp?.id) { mutableStateOf(existingApp?.description ?: "") }
    var category by remember(existingApp?.id) {
        mutableStateOf(AppCategory.fromString(existingApp?.category ?: AppCategory.TOOLS.displayName))
    }
    var testingInstructions by remember(existingApp?.id) { mutableStateOf(existingApp?.testingInstructions ?: "") }
    var testingContact by remember(existingApp?.id) { mutableStateOf(existingApp?.testingContact ?: "") }
    var iconBase64 by remember(existingApp?.id) { mutableStateOf(existingApp?.iconBase64 ?: "") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPreview by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            Validators.validateAndEncodeAppIcon(context, uri)
                .onSuccess { encoded ->
                    iconBase64 = encoded
                    errorMessage = null
                }
                .onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Invalid image selected."
                }
        }
    }

    fun validateInputs(): String? {
        if (appName.trim().length !in 2..60) return "App Name must be 2 to 60 characters."
        if (developerName.trim().length !in 2..60) return "Developer Name must be 2 to 60 characters."
        if (!Validators.isValidPackageName(packageName)) return "Package Name must follow Android format (e.g., com.studio.myapp)."
        if (!Validators.isValidPlayStoreUrl(playStoreUrl)) return "Google Play URL must start with https://play.google.com/store/apps/details?id=..."
        if (description.trim().length !in 10..1000) return "Description must be 10 to 1000 characters."
        if (testingInstructions.trim().length !in 10..1500) return "Testing Instructions must be 10 to 1500 characters."
        return null
    }

    fun submitWithStatus(status: AppStatus) {
        val validationError = validateInputs()
        if (validationError != null) {
            errorMessage = validationError
            return
        }
        errorMessage = null
        isSaving = true
        scope.launch {
            val result = onSaveApp(
                appName,
                developerName,
                packageName,
                playStoreUrl,
                description,
                category,
                testingInstructions,
                testingContact,
                iconBase64,
                status
            )
            isSaving = false
            result.onSuccess { onBackClick() }
                .onFailure { err ->
                    errorMessage = friendlyFirestoreMessage(err, "Unable to save app listing.")
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(
            title = if (isEdit) "Edit App" else "Add Your App",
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
                // Icon Upload Row
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconAvatar(
                            appName = appName.ifBlank { "App" },
                            iconBase64 = iconBase64,
                            size = 64.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Icon", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "PNG, JPEG, or WebP (max 2 MB)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("upload_icon_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Icon")
                        }
                    }
                }

                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("App Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_name_input")
                )

                OutlinedTextField(
                    value = developerName,
                    onValueChange = { developerName = it },
                    label = { Text("Developer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("developer_name_input")
                )

                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Android Package Name *") },
                    placeholder = { Text("com.yourstudio.yourapp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("package_name_input")
                )

                OutlinedTextField(
                    value = playStoreUrl,
                    onValueChange = { playStoreUrl = it },
                    label = { Text("Google Play Store URL *") },
                    placeholder = { Text("https://play.google.com/store/apps/details?id=...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("play_url_input")
                )

                Text("App Category *", style = MaterialTheme.typography.titleSmall)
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
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("App Description *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("app_description_input")
                )

                OutlinedTextField(
                    value = testingInstructions,
                    onValueChange = { testingInstructions = it },
                    label = { Text("Testing Instructions *") },
                    placeholder = { Text("Describe which screens, flows, or features testers should focus on.") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("testing_instructions_input")
                )

                OutlinedTextField(
                    value = testingContact,
                    onValueChange = { testingContact = it },
                    label = { Text("Testing Contact Info (Optional)") },
                    placeholder = { Text("Support email or opt-in tester group note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("testing_contact_input")
                )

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

                OutlinedButton(
                    onClick = { showPreview = true },
                    modifier = Modifier.fillMaxWidth().testTag("preview_app_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Preview App")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { submitWithStatus(AppStatus.DRAFT) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("save_draft_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Draft")
                    }
                    Button(
                        onClick = { submitWithStatus(AppStatus.PUBLISHED) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("publish_app_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (isEdit) "Update & Publish" else "Publish App")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPreview) {
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("App Listing Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconAvatar(appName = appName.ifBlank { "App" }, iconBase64 = iconBase64, size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(appName.ifBlank { "Untitled App" }, style = MaterialTheme.typography.titleMedium)
                            Text("by ${developerName.ifBlank { "Developer" }}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    StatusBadge(
                        label = category.displayName,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(packageName.ifBlank { "com.example.app" }, style = MaterialTheme.typography.labelSmall)
                    Text(description.ifBlank { "No description entered yet." }, style = MaterialTheme.typography.bodySmall)
                    Text("Instructions: ${testingInstructions.ifBlank { "None yet" }}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPreview = false }) { Text("Close") }
            }
        )
    }
}
