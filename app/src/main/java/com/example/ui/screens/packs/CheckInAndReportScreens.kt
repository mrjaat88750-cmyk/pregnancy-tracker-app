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
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyCyan
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import kotlinx.coroutines.launch
import java.util.Locale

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
    val s = LocalAppStrings.current
    val extras = LocalLocalizedExtras.current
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
        TestCircleTopBar(
            title = String.format(Locale.getDefault(), s.dailyCheckinTopBarFormat, dayNumber),
            onBackClick = onBackClick
        )

        when (packState) {
            is UiState.Loading -> LoadingStateView(s.preparingCheckin)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateView(packState.message) }
            is UiState.Success -> {
                val pack = packState.data
                val existingCheckIns = (userCheckInsState as? UiState.Success)?.data.orEmpty()
                val alreadyCheckedIn = existingCheckIns.any { it.dayNumber == dayNumber }

                if (pack == null) {
                    Box(Modifier.padding(16.dp)) { ErrorStateView(s.packNotFound) }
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
                            contentDescription = s.checkedInStatus,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (earnedSparksResult != null) {
                                String.format(Locale.getDefault(), s.dayCheckinRecordedFormat, dayNumber)
                            } else {
                                String.format(Locale.getDefault(), s.dayAlreadyCompletedFormat, dayNumber)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                earnedSparksResult != null && earnedSparksResult!! > 0 ->
                                    String.format(Locale.getDefault(), s.checkinEarnedCoinsFormat, earnedSparksResult!!)
                                earnedSparksResult != null ->
                                    String.format(
                                        Locale.getDefault(),
                                        s.checkinCompletedThanksFormat,
                                        pack.appName,
                                        pack.durationDays
                                    )
                                else -> s.checkinDuplicateNote
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = onBackClick, shape = RoundedCornerShape(14.dp)) {
                            Text(s.backToTimelineBtn)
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
                                        text = String.format(Locale.getDefault(), s.appDayFormat, pack.appName, dayNumber),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${s.todaysInstructionsLabel}\n${pack.testingInstructions}",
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
                                        text = s.honestFeedbackNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = functionalityNotes,
                                onValueChange = { functionalityNotes = it },
                                label = { Text(s.functionalityInputLabel) },
                                placeholder = { Text(s.functionalityInputHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_functionality_input")
                            )

                            OutlinedTextField(
                                value = usabilityFeedback,
                                onValueChange = { usabilityFeedback = it },
                                label = { Text(s.usabilityInputLabel) },
                                placeholder = { Text(s.usabilityInputHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_usability_input")
                            )

                            OutlinedTextField(
                                value = bugsEncountered,
                                onValueChange = { bugsEncountered = it },
                                label = { Text(s.bugsInputLabel) },
                                placeholder = { Text(s.bugsInputHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("checkin_bugs_input")
                            )

                            OutlinedTextField(
                                value = suggestions,
                                onValueChange = { suggestions = it },
                                label = { Text(s.suggestionsInputLabel) },
                                placeholder = { Text(s.suggestionsInputHint) },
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
                                    text = s.voluntaryCheckinCheckbox,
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
                                                errorMessage = friendlyFirestoreMessage(err, extras.unableSubmitCheckinMsg)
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
                                    Text(String.format(Locale.getDefault(), s.submitDayCheckinFormat, dayNumber))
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
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TestCircleTopBar(title = s.testingReportTitle, onBackClick = onBackClick)

        val packs = (myPacksState as? UiState.Success)?.data.orEmpty()
        val checkIns = (checkInsState as? UiState.Success)?.data.orEmpty()
        val feedback = (feedbackState as? UiState.Success)?.data.orEmpty()

        val activePacks = packs.count { it.status == PackStatus.ACTIVE.name }
        val completedPacks = packs.count { it.status == PackStatus.COMPLETED.name }
        val participationDays = checkIns.size
        val expectedDays = packs
            .filter { it.status == PackStatus.ACTIVE.name || it.status == PackStatus.COMPLETED.name }
            .sumOf {
                if (it.status == PackStatus.COMPLETED.name) it.durationDays.coerceIn(14, 15)
                else DateTimeUtils.computeCurrentPackDay(it)
            }
        val missedDays = (expectedDays - participationDays).coerceAtLeast(0)
        val completionRatio = if (expectedDays > 0) (participationDays.toFloat() / expectedDays.toFloat()).coerceIn(0f, 1f) else 0f

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatCard(s.activePacksLabel, activePacks.toString(), Modifier.weight(1f))
                    ReportStatCard(s.statusCompleted, completedPacks.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatCard(s.checkInsLabel, participationDays.toString(), Modifier.weight(1f))
                    ReportStatCard(s.feedbackSentLabel, feedback.size.toString(), Modifier.weight(1f))
                    ReportStatCard(s.missedDaysLabel, missedDays.toString(), Modifier.weight(1f))
                }
            }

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
                            Text(s.overallConsistencyLabel, style = MaterialTheme.typography.titleSmall)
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

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.cycleActivityGridTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.cycleActivityGridSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val completedDayNumbers = checkIns.map { it.dayNumber }.toSet()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..14).chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                                text = "${s.dayShortPrefix}$day",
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

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.checkinDistributionTitle, style = MaterialTheme.typography.titleMedium)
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
                            Text(String.format(Locale.getDefault(), s.dayNumberFormat, 1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format(Locale.getDefault(), s.dayNumberFormat, 7), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format(Locale.getDefault(), s.dayNumberFormat, 14), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(s.dailyCheckinHistoryTitle, style = MaterialTheme.typography.titleLarge)
            }

            if (checkIns.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.EventAvailable,
                        title = s.noCheckinsTitle,
                        subtitle = s.noCheckinsSubtitle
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
                                    label = String.format(Locale.getDefault(), s.dayNumberFormat, checkIn.dayNumber),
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
                                String.format(Locale.getDefault(), s.usabilityFormat, checkIn.usabilityFeedback),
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
