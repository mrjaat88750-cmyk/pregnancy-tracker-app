package com.example.ui.screens.packs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackStatus
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.remote.friendlyFirestoreMessage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.TestCircleTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyCyan
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch

@Composable
fun DailyCheckInScreen(
    dayNumber: Int,
    authorName: String,
    packState: UiState<TestingPack?>,
    userCheckInsState: UiState<List<DailyCheckIn>>,
    onBackClick: () -> Unit,
    onSubmitCheckIn: suspend (
        pack: TestingPack,
        appOwnerId: String,
        authorName: String,
        dayNumber: Int,
        voluntaryConfirmed: Boolean,
        functionalityNotes: String,
        usabilityFeedback: String,
        bugsEncountered: String,
        suggestions: String
    ) -> Result<Int>
) {
    val scope = rememberCoroutineScope()
    var voluntaryConfirmed by remember { mutableStateOf(false) }
    var functionalityNotes by remember { mutableStateOf("") }
    var usabilityFeedback by remember { mutableStateOf("") }
    var bugsEncountered by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var earnedSparksResult by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Day $dayNumber Daily Check-in", onBackClick = onBackClick)

        when (packState) {
            is UiState.Loading -> LoadingStateView("Preparing check-in...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(packState.message) }
            is UiState.Success -> {
                val pack = packState.data
                val existingCheckIns = (userCheckInsState as? UiState.Success)?.data.orEmpty()
                val alreadyCheckedIn = existingCheckIns.any { it.dayNumber == dayNumber }

                if (pack == null) {
                    Box(Modifier.padding(16.dp)) { ErrorStateView("Testing Pack not found.") }
                } else if (earnedSparksResult != null || alreadyCheckedIn) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Checked in",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (earnedSparksResult != null) {
                                "Day $dayNumber Check-in Recorded!"
                            } else {
                                "Day $dayNumber Already Completed"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (earnedSparksResult != null) {
                                "Thank you for sharing genuine testing feedback for ${pack.appName}. You earned +${earnedSparksResult} virtual Sparks for community participation."
                            } else {
                                "Duplicate daily check-ins are prevented so pack participation logs stay accurate."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = onBackClick, shape = RoundedCornerShape(14.dp)) {
                            Text("Back to Pack Timeline")
                        }
                    }
                } else {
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
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "${pack.appName} • Day $dayNumber",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Today's Testing Instructions:\n${pack.testingInstructions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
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
                                        text = "Honest feedback only: TestCircle never verifies device app usage externally and never rewards positive Play Store ratings or 5-star reviews.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = functionalityNotes,
                                onValueChange = { functionalityNotes = it },
                                label = { Text("App Functionality Notes *") },
                                placeholder = { Text("What flows did you test today and how did they behave?") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_functionality_input")
                            )

                            OutlinedTextField(
                                value = usabilityFeedback,
                                onValueChange = { usabilityFeedback = it },
                                label = { Text("Usability Feedback *") },
                                placeholder = { Text("Was navigation clear, responsive, and easy to understand?") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_usability_input")
                            )

                            OutlinedTextField(
                                value = bugsEncountered,
                                onValueChange = { bugsEncountered = it },
                                label = { Text("Bugs Encountered (Optional)") },
                                placeholder = { Text("Crashes, layout overlaps, slow loading, or edge cases") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_bugs_input")
                            )

                            OutlinedTextField(
                                value = suggestions,
                                onValueChange = { suggestions = it },
                                label = { Text("Suggestions for Improvement (Optional)") },
                                placeholder = { Text("Actionable UX or feature suggestions for the developer") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_suggestions_input")
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = voluntaryConfirmed,
                                    onCheckedChange = { voluntaryConfirmed = it },
                                    modifier = Modifier.testTag("checkin_voluntary_checkbox")
                                )
                                Text(
                                    text = "I confirm this check-in reflects my genuine, voluntary testing participation today.",
                                    style = MaterialTheme.typography.bodySmall,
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

                            Button(
                                onClick = {
                                    errorMessage = null
                                    submitting = true
                                    scope.launch {
                                        val res = onSubmitCheckIn(
                                            pack,
                                            pack.creatorId,
                                            authorName,
                                            dayNumber,
                                            voluntaryConfirmed,
                                            functionalityNotes,
                                            usabilityFeedback,
                                            bugsEncountered,
                                            suggestions
                                        )
                                        submitting = false
                                        res.onSuccess { earned -> earnedSparksResult = earned }
                                            .onFailure { err ->
                                                errorMessage = friendlyFirestoreMessage(err, "Unable to submit daily check-in.")
                                            }
                                    }
                                },
                                enabled = !submitting && voluntaryConfirmed &&
                                    functionalityNotes.trim().length >= 3 &&
                                    usabilityFeedback.trim().length >= 3,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_checkin_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (submitting) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Submit Day $dayNumber Check-in")
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TestingReportScreen(
    myPacksState: UiState<List<TestingPack>>,
    checkInsState: UiState<List<DailyCheckIn>>,
    feedbackState: UiState<List<TestingFeedback>>,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = "Testing Report", onBackClick = onBackClick)

        val packs = (myPacksState as? UiState.Success)?.data.orEmpty()
        val checkIns = (checkInsState as? UiState.Success)?.data.orEmpty()
        val feedback = (feedbackState as? UiState.Success)?.data.orEmpty()

        val activePacks = packs.count { it.status == PackStatus.ACTIVE.name }
        val completedPacks = packs.count { it.status == PackStatus.COMPLETED.name }
        val participationDays = checkIns.size
        val expectedDays = packs
            .filter { it.status == PackStatus.ACTIVE.name || it.status == PackStatus.COMPLETED.name }
            .sumOf {
                if (it.status == PackStatus.COMPLETED.name) 14
                else DateTimeUtils.computeCurrentPackDay(it)
            }
        val missedDays = (expectedDays - participationDays).coerceAtLeast(0)
        val completionRatio = if (expectedDays > 0) (participationDays.toFloat() / expectedDays.toFloat()).coerceIn(0f, 1f) else 0f

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stat Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatCard("Active Packs", activePacks.toString(), Modifier.weight(1f))
                    ReportStatCard("Completed", completedPacks.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatCard("Check-ins", participationDays.toString(), Modifier.weight(1f))
                    ReportStatCard("Feedback Sent", feedback.size.toString(), Modifier.weight(1f))
                    ReportStatCard("Missed Days", missedDays.toString(), Modifier.weight(1f))
                }
            }

            // Progress Bar Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Overall Testing Consistency", style = MaterialTheme.typography.titleSmall)
                            Text("${(completionRatio * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { completionRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            // Calendar-style 14-day Activity Grid
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("14-Day Cycle Activity Grid", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Completed days across your Testing Packs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val completedDayNumbers = checkIns.map { it.dayNumber }.toSet()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..14).chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    week.forEach { day ->
                                        val hit = day in completedDayNumbers
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (hit) EmeraldContainer
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "D$day",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (hit) FontWeight.Bold else FontWeight.Normal,
                                                color = if (hit) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Simple Canvas Bar Chart by Day
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Check-in Distribution (Days 1–14)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        val countsByDay = (1..14).map { d -> checkIns.count { it.dayNumber == d } }
                        val maxCount = (countsByDay.maxOrNull() ?: 1).coerceAtLeast(1)
                        val barColor = RoyalBlue
                        val trackColor = SkyCyan.copy(alpha = 0.2f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            val slotWidth = size.width / 14f
                            val barWidth = slotWidth * 0.55f
                            countsByDay.forEachIndexed { idx, count ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                                val ratio = count.toFloat() / maxCount.toFloat()
                                val barHeight = (size.height * ratio).coerceAtLeast(if (count > 0) 14f else 0f)
                                if (barHeight > 0f) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - barHeight),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Day 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Day 7", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Day 14", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // History list
            item {
                Text("Daily Check-in History", style = MaterialTheme.typography.titleLarge)
            }

            if (checkIns.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.EventAvailable,
                        title = "No Check-ins Logged Yet",
                        subtitle = "Your completed daily check-ins and feedback logs across all Testing Packs will appear here."
                    )
                }
            } else {
                items(checkIns, key = { it.id }) { checkIn ->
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
                                StatusBadge(
                                    label = "Day ${checkIn.dayNumber}",
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldSuccess
                                )
                                Text(
                                    text = DateTimeUtils.formatDateTime(checkIn.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(checkIn.functionalityNotes, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Usability: ${checkIn.usabilityFeedback}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
