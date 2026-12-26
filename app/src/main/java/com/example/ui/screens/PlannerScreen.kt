package com.example.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ContentCalendarItem
import com.example.model.ContentIdeaSuggestion
import com.example.model.InstagramAccount
import com.example.ui.theme.LocalGrowthColors
import com.example.viewmodel.AiOpState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PlannerScreen(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    calendarState: UiDataState<List<ContentCalendarItem>>,
    plannerIdeasState: AiOpState<List<ContentIdeaSuggestion>>
) {
    val context = LocalContext.current
    val growthColors = LocalGrowthColors.current
    val items = (calendarState as? UiDataState.Success)?.data.orEmpty()

    val todayCal = remember { Calendar.getInstance() }
    var visibleYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var visibleMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateStr by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time))
    }

    var editingItem by remember { mutableStateOf<ContentCalendarItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val monthLabel = remember(visibleYear, visibleMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, visibleYear)
            set(Calendar.MONTH, visibleMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.US).format(c.time)
    }

    val daysInMonth = remember(visibleYear, visibleMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, visibleYear)
            set(Calendar.MONTH, visibleMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = c.get(Calendar.DAY_OF_WEEK) - 1
        val maxDay = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Int?>()
        repeat(firstDayOffset) { cells.add(null) }
        for (d in 1..maxDay) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    val datePrefix = remember(visibleYear, visibleMonth) {
        String.format(Locale.US, "%04d-%02d-", visibleYear, visibleMonth + 1)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = ContentCalendarItem(
                        accountId = activeAccount?.id ?: "",
                        scheduledDate = selectedDateStr,
                        scheduledTime = "18:00",
                        contentType = "REEL",
                        status = "IDEA",
                        reminderEnabled = true
                    )
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_planner_item_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Schedule content")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Monthly Calendar Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (visibleMonth == 0) {
                                    visibleMonth = 11
                                    visibleYear -= 1
                                } else visibleMonth -= 1
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            Text(monthLabel, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = {
                                if (visibleMonth == 11) {
                                    visibleMonth = 0
                                    visibleYear += 1
                                } else visibleMonth += 1
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        daysInMonth.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(modifier = Modifier.weight(1f).height(42.dp))
                                    } else {
                                        val fullDate = "$datePrefix${String.format(Locale.US, "%02d", day)}"
                                        val isSelected = fullDate == selectedDateStr
                                        val hasPosts = items.any { it.scheduledDate == fullDate }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                )
                                                .clickable { selectedDateStr = fullDate },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = day.toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (hasPosts) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                else growthColors.chartCoral
                                                            )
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

            // AI Idea Generator Banner
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AI Content Ideas", style = MaterialTheme.typography.titleMedium)
                            Button(
                                onClick = { viewModel.generatePlannerIdeas(activeAccount?.niche ?: "Creator") },
                                enabled = plannerIdeasState !is AiOpState.Loading,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (plannerIdeasState is AiOpState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Inspire Me")
                                }
                            }
                        }
                        when (plannerIdeasState) {
                            is AiOpState.Success -> {
                                plannerIdeasState.data.forEach { idea ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${idea.contentType} • Best at ${idea.bestTime}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(idea.title, style = MaterialTheme.typography.titleSmall)
                                                Text(idea.hook, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            TextButton(onClick = {
                                                viewModel.saveCalendarItem(
                                                    ContentCalendarItem(
                                                        accountId = activeAccount?.id ?: "",
                                                        title = idea.title,
                                                        contentType = idea.contentType,
                                                        scheduledDate = selectedDateStr,
                                                        scheduledTime = idea.bestTime,
                                                        draftCaption = idea.hook,
                                                        status = "IDEA",
                                                        reminderEnabled = true
                                                    )
                                                )
                                            }) {
                                                Text("Add")
                                            }
                                        }
                                    }
                                }
                            }
                            is AiOpState.Error -> Text(plannerIdeasState.message, color = MaterialTheme.colorScheme.error)
                            else -> Text(
                                "Recommended publishing cadence: 3 Reels + 2 Carousels per week at 18:00–20:00.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Scheduled & Draft Items
            item {
                Text(
                    text = "Content Pipeline (${items.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (items.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val emptyPainter = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_empty_planner)
                            } else null
                            AsyncImage(
                                model = R.drawable.img_empty_planner,
                                contentDescription = "Empty content calendar illustration",
                                placeholder = emptyPainter,
                                error = emptyPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text("Plan your next viral Reel or Carousel", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap + to schedule a post idea, save draft captions, and set publishing reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(items, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.scheduledDate == selectedDateStr) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${item.contentType} • ${item.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = {
                                        val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                            data = CalendarContract.Events.CONTENT_URI
                                            putExtra(CalendarContract.Events.TITLE, "IG ${item.contentType}: ${item.title}")
                                            putExtra(CalendarContract.Events.DESCRIPTION, item.draftCaption)
                                        }
                                        runCatching { context.startActivity(calIntent) }
                                    }) {
                                        Icon(Icons.Rounded.CalendarToday, contentDescription = "Add to device calendar")
                                    }
                                    IconButton(onClick = {
                                        editingItem = item
                                        showEditor = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit content item")
                                    }
                                    IconButton(onClick = { viewModel.deleteCalendarItem(item.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete content item")
                                    }
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${item.scheduledDate} at ${item.scheduledTime}" + if (item.reminderEnabled) "  •  Reminder On" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (item.draftCaption.isNotBlank()) {
                                Text(item.draftCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && editingItem != null) {
        PlannerItemDialog(
            initial = editingItem!!,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                viewModel.saveCalendarItem(saved)
                showEditor = false
            }
        )
    }
}

@Composable
private fun PlannerItemDialog(
    initial: ContentCalendarItem,
    onDismiss: () -> Unit,
    onSave: (ContentCalendarItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var contentType by remember { mutableStateOf(initial.contentType) }
    var date by remember { mutableStateOf(initial.scheduledDate) }
    var time by remember { mutableStateOf(initial.scheduledTime) }
    var draftCaption by remember { mutableStateOf(initial.draftCaption) }
    var status by remember { mutableStateOf(initial.status) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Schedule Content" else "Edit Content Plan") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Content Title / Hook") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("REEL", "CAROUSEL", "POST", "STORY").forEach { t ->
                        FilterChip(selected = contentType == t, onClick = { contentType = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("IDEA", "DRAFT", "SCHEDULED", "PUBLISHED").forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(
                    value = draftCaption,
                    onValueChange = { draftCaption = it },
                    label = { Text("Draft Caption & Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enable Reminder", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            contentType = contentType,
                            scheduledDate = date,
                            scheduledTime = time,
                            draftCaption = draftCaption,
                            status = status,
                            reminderEnabled = reminder
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
