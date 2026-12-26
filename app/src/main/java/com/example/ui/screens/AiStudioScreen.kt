package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CaptionGenerationResult
import com.example.model.ContentCalendarItem
import com.example.model.HashtagCollection
import com.example.model.HashtagGenerationResult
import com.example.model.InstagramAccount
import com.example.model.SavedCaption
import com.example.ui.theme.LocalGrowthColors
import com.example.viewmodel.AiOpState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AiStudioScreen(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    captionState: AiOpState<CaptionGenerationResult>,
    hashtagState: AiOpState<HashtagGenerationResult>,
    savedCaptionsState: UiDataState<List<SavedCaption>>,
    savedHashtagsState: UiDataState<List<HashtagCollection>>,
    onCopiedNotice: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("AI Captions", "AI Hashtags", "Saved Library")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        when (selectedTab) {
            0 -> AiCaptionGeneratorTab(viewModel, activeAccount, captionState, onCopiedNotice)
            1 -> AiHashtagGeneratorTab(viewModel, activeAccount, hashtagState, onCopiedNotice)
            2 -> SavedLibraryTab(viewModel, savedCaptionsState, savedHashtagsState, onCopiedNotice)
        }
    }
}

@Composable
private fun AiCaptionGeneratorTab(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    captionState: AiOpState<CaptionGenerationResult>,
    onCopiedNotice: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val postTypes = listOf("Reels", "Photos", "Travel", "Personal", "Business", "Motivational", "Romantic", "Funny")
    val tones = listOf("Authentic", "Storytelling", "Bold Hook", "Educational", "Witty")

    var selectedType by remember { mutableStateOf("Reels") }
    var selectedTone by remember { mutableStateOf("Authentic") }
    var topic by remember { mutableStateOf("") }
    var niche by remember(activeAccount) { mutableStateOf(activeAccount?.niche ?: "Travel & Lifestyle") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Caption Format", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        postTypes.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                    Text("Tone Style", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tones.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { selectedTone = tone },
                                label = { Text(tone) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("What is your post or Reel about?") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("caption_topic_input")
                    )
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { niche = it },
                        label = { Text("Target Audience / Niche") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.generateCaptions(selectedType, topic, selectedTone, niche) },
                        enabled = captionState !is AiOpState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_captions_button")
                    ) {
                        if (captionState is AiOpState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Crafting Captions...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Captions")
                        }
                    }
                }
            }
        }

        when (captionState) {
            is AiOpState.Error -> {
                item {
                    Text(captionState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is AiOpState.Success -> {
                items(captionState.data.variants) { variant ->
                    val fullText = buildString {
                        append(variant.captionBody)
                        append("\n\n")
                        append(variant.callToAction)
                        if (variant.hashtags.isNotEmpty()) {
                            append("\n\n")
                            append(variant.hashtags.joinToString(" "))
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "${variant.styleLabel} • ${variant.emojis.joinToString(" ")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(variant.captionBody, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "CTA: ${variant.callToAction}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = variant.hashtags.joinToString(" "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(fullText))
                                        onCopiedNotice("Caption copied")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy")
                                }
                                Button(
                                    onClick = {
                                        viewModel.saveCaptionVariant(
                                            postType = selectedType,
                                            toneStyle = variant.styleLabel,
                                            topic = topic,
                                            captionBody = variant.captionBody,
                                            cta = variant.callToAction,
                                            hashtags = variant.hashtags
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
                                    viewModel.saveCalendarItem(
                                        ContentCalendarItem(
                                            accountId = activeAccount?.id ?: "",
                                            title = topic.ifBlank { "$selectedType Draft" }.take(80),
                                            contentType = if (selectedType == "Reels") "REEL" else "POST",
                                            scheduledDate = today,
                                            scheduledTime = "18:00",
                                            draftCaption = "${variant.captionBody}\n\n${variant.callToAction}",
                                            hashtagsText = variant.hashtags.joinToString(" "),
                                            status = "DRAFT",
                                            reminderEnabled = true
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send Draft to Content Planner")
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiHashtagGeneratorTab(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    hashtagState: AiOpState<HashtagGenerationResult>,
    onCopiedNotice: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val growthColors = LocalGrowthColors.current
    var topic by remember { mutableStateOf("") }
    var niche by remember(activeAccount) { mutableStateOf(activeAccount?.niche ?: "Photography") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Hashtag Strategy", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Post Topic or Subject") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hashtag_topic_input")
                    )
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { niche = it },
                        label = { Text("Account Niche") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.generateHashtags(topic, niche) },
                        enabled = hashtagState !is AiOpState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_hashtags_button")
                    ) {
                        if (hashtagState is AiOpState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Researching Niche Tags...")
                        } else {
                            Text("Generate Hashtag Groups")
                        }
                    }
                }
            }
        }

        when (hashtagState) {
            is AiOpState.Error -> {
                item { Text(hashtagState.message, color = MaterialTheme.colorScheme.error) }
            }
            is AiOpState.Success -> {
                val res = hashtagState.data
                val allTags = (res.popularTags + res.mediumTags + res.nicheTags).joinToString(" ")
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HashtagTierBlock("Popular Discovery", res.popularTags, growthColors.chartCoral)
                            HashtagTierBlock("Medium Competition", res.mediumTags, growthColors.chartViolet)
                            HashtagTierBlock("Niche & Community", res.nicheTags, growthColors.positive)
                            Text(
                                text = "Strategy: ${res.strategyTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(allTags))
                                        onCopiedNotice("All hashtags copied")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy All")
                                }
                                Button(
                                    onClick = { viewModel.saveGeneratedHashtags(res) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Set")
                                }
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HashtagTierBlock(
    title: String,
    tags: List<String>,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tags.forEach { tag ->
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedLibraryTab(
    viewModel: MainViewModel,
    savedCaptionsState: UiDataState<List<SavedCaption>>,
    savedHashtagsState: UiDataState<List<HashtagCollection>>,
    onCopiedNotice: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val captions = (savedCaptionsState as? UiDataState.Success)?.data.orEmpty()
    val hashtags = (savedHashtagsState as? UiDataState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Saved Captions (${captions.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (captions.isEmpty()) {
            item {
                Text("No saved captions yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(captions, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.postType} • ${item.toneStyle}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row {
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString("${item.captionText}\n\n${item.callToAction}\n\n${item.hashtags.joinToString(" ")}"))
                                    onCopiedNotice("Caption copied")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy caption")
                                }
                                IconButton(onClick = { viewModel.deleteSavedCaption(item.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete caption")
                                }
                            }
                        }
                        Text(item.captionText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Saved Hashtag Sets (${hashtags.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (hashtags.isEmpty()) {
            item {
                Text("No saved hashtag collections yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(hashtags, key = { it.id }) { set ->
                val combined = (set.popularTags + set.mediumTags + set.nicheTags).joinToString(" ")
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${set.topic} (${set.niche})", style = MaterialTheme.typography.titleSmall)
                            Row {
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(combined))
                                    onCopiedNotice("Hashtags copied")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hashtags")
                                }
                                IconButton(onClick = { viewModel.deleteHashtagCollection(set.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete hashtag set")
                                }
                            }
                        }
                        Text(combined, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
