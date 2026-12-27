package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ModeComment
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import com.example.core.GrowthAnalyticsCalculator
import com.example.model.CompetitorAnalysis
import com.example.model.CompetitorInsightResult
import com.example.model.FollowerSnapshot
import com.example.model.GrowthAuditResult
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import com.example.model.ProfileOptimizationResult
import com.example.ui.components.FollowerGrowthLineChart
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.LocalGrowthColors
import com.example.viewmodel.AiOpState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState
import java.util.Locale

@Composable
fun AnalyticsScreen(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    snapshotsState: UiDataState<List<FollowerSnapshot>>,
    postsState: UiDataState<List<PostAnalytics>>,
    competitorsState: UiDataState<List<CompetitorAnalysis>>,
    growthAuditState: AiOpState<GrowthAuditResult>,
    profileOptState: AiOpState<ProfileOptimizationResult>,
    competitorAiState: AiOpState<CompetitorInsightResult>
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Growth", "Engagement", "Profile Audit", "Competitors")

    val allSnapshots = (snapshotsState as? UiDataState.Success)?.data.orEmpty()
    val allPosts = (postsState as? UiDataState.Success)?.data.orEmpty()
    val competitors = (competitorsState as? UiDataState.Success)?.data.orEmpty()

    val snapshots = remember(allSnapshots, activeAccount) {
        if (activeAccount != null) allSnapshots.filter { it.accountId == activeAccount.id } else emptyList()
    }
    val posts = remember(allPosts, activeAccount) {
        if (activeAccount != null) allPosts.filter { it.accountId == activeAccount.id } else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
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
            0 -> GrowthAnalyzerTab(viewModel, activeAccount, snapshots, posts, growthAuditState)
            1 -> EngagementAnalyzerTab(posts, activeAccount)
            2 -> ProfileOptimizationTab(viewModel, activeAccount, profileOptState)
            3 -> CompetitorAnalysisTab(viewModel, activeAccount, competitors, competitorAiState)
        }
    }
}

@Composable
private fun GrowthAnalyzerTab(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    snapshots: List<FollowerSnapshot>,
    posts: List<PostAnalytics>,
    growthAuditState: AiOpState<GrowthAuditResult>
) {
    val growthColors = LocalGrowthColors.current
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
                    Text("Followers Growth Over Time", style = MaterialTheme.typography.titleMedium)
                    FollowerGrowthLineChart(snapshots = snapshots)
                    if (snapshots.isNotEmpty()) {
                        val summary = remember(snapshots) {
                            GrowthAnalyticsCalculator.computeGrowthSummary(snapshots)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Latest Day: ${GrowthAnalyticsCalculator.formatSignedDelta(summary.dailyGain)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (summary.dailyGain >= 0L) growthColors.positive else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "7D: ${GrowthAnalyticsCalculator.formatSignedDelta(summary.weeklyGain)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Period: ${GrowthAnalyticsCalculator.formatSignedDelta(summary.periodNetGain)} (${GrowthAnalyticsCalculator.formatGrowthPercent(summary.growthRatePercent)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (summary.isIncreasing) growthColors.positive else MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Avg ${String.format(Locale.US, "%.1f", summary.avgDailyGain)}/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "30D Pace Projection: ${formatCompactCount(summary.projected30DayFollowers)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        if (activeAccount != null) {
            item {
                Button(
                    onClick = { viewModel.runGrowthAudit(activeAccount, snapshots, posts) },
                    enabled = growthAuditState !is AiOpState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (growthAuditState is AiOpState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing Growth Drivers...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Organic Growth Strategy")
                    }
                }
            }
        }

        when (growthAuditState) {
            is AiOpState.Success -> {
                val audit = growthAuditState.data
                item {
                    StrategySectionCard(
                        title = "Top Content Drivers",
                        items = audit.topContentDrivers,
                        accent = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    StrategySectionCard(
                        title = "Authentic Follower Strategies",
                        items = audit.organicStrategies,
                        accent = growthColors.positive
                    )
                }
                item {
                    StrategySectionCard(
                        title = "Best Times to Post",
                        items = audit.bestPostingTimes,
                        accent = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            is AiOpState.Error -> {
                item {
                    Text(
                        text = growthAuditState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun EngagementAnalyzerTab(
    posts: List<PostAnalytics>,
    activeAccount: InstagramAccount?
) {
    val growthColors = LocalGrowthColors.current
    val breakdown = remember(posts) { GrowthAnalyticsCalculator.computeFormatAverages(posts) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Format Engagement Comparison", style = MaterialTheme.typography.titleMedium)
                    FormatComparisonBar("Reels", breakdown.reelAverageEr, growthColors.chartCoral)
                    FormatComparisonBar("Carousels", breakdown.carouselAverageEr, growthColors.chartViolet)
                    FormatComparisonBar("Photos", breakdown.imageAverageEr, growthColors.chartAmber)
                    if (activeAccount != null && posts.isNotEmpty()) {
                        Text(
                            text = "Top Format: ${breakdown.bestFormat} (${String.format(Locale.US, "%.2f%%", breakdown.bestFormatEr)} ER) — prioritize high save-to-reach formats for Explore & Reels distribution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (posts.isEmpty()) {
            item {
                Text(
                    text = "No posts tracked yet. Connect a Demo or Meta OAuth account on the Dashboard.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${post.mediaType} • ${post.postedAtLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${String.format(Locale.US, "%.2f%%", post.engagementRate)} ER",
                                style = MaterialTheme.typography.titleSmall,
                                color = growthColors.positive,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = post.captionSnippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricMini(Icons.Rounded.Favorite, formatCompactCount(post.likes), "Likes")
                            MetricMini(Icons.Rounded.ModeComment, formatCompactCount(post.comments), "Comments")
                            MetricMini(Icons.Rounded.Bookmark, formatCompactCount(post.saves), "Saves")
                            MetricMini(Icons.Rounded.Share, formatCompactCount(post.shares), "Shares")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatComparisonBar(label: String, rate: Double, color: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(String.format(Locale.US, "%.2f%%", rate), style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { (rate / 12.0).toFloat().coerceIn(0f, 1f) },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

@Composable
private fun MetricMini(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ProfileOptimizationTab(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    profileOptState: AiOpState<ProfileOptimizationResult>
) {
    val clipboard = LocalClipboardManager.current
    var username by remember(activeAccount) { mutableStateOf(activeAccount?.username ?: "") }
    var bio by remember(activeAccount) { mutableStateOf(activeAccount?.bio ?: "") }
    var niche by remember(activeAccount) { mutableStateOf(activeAccount?.niche ?: "") }
    var hasPhoto by remember(activeAccount) { mutableStateOf(true) }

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
                    Text("Instagram Profile Audit", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { niche = it },
                        label = { Text("Target Niche") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Current Bio Description") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Clear high-contrast profile photo set?", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = hasPhoto, onCheckedChange = { hasPhoto = it })
                    }
                    Button(
                        onClick = { viewModel.runProfileOptimization(username, bio, niche, hasPhoto) },
                        enabled = profileOptState !is AiOpState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("optimize_profile_button")
                    ) {
                        if (profileOptState is AiOpState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Audit & Optimize Bio")
                        }
                    }
                }
            }
        }

        when (profileOptState) {
            is AiOpState.Success -> {
                val res = profileOptState.data
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Profile Readiness Score: ${res.overallScore}/100",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Username: ${res.usernameFeedback}", style = MaterialTheme.typography.bodyMedium)
                            Text("Bio Review: ${res.bioAnalysis}", style = MaterialTheme.typography.bodyMedium)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Suggested Optimized Bio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(res.suggestedBioRewrite, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = { clipboard.setText(AnnotatedString(res.suggestedBioRewrite)) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Copy Suggested Bio")
                                    }
                                }
                            }
                            Text("CTA Idea: ${res.ctaSuggestion}", style = MaterialTheme.typography.bodyMedium)
                            res.consistencyTips.forEach { tip ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(tip, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            is AiOpState.Error -> {
                item {
                    Text(profileOptState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun CompetitorAnalysisTab(
    viewModel: MainViewModel,
    activeAccount: InstagramAccount?,
    competitors: List<CompetitorAnalysis>,
    competitorAiState: AiOpState<CompetitorInsightResult>
) {
    var handle by remember { mutableStateOf("") }
    var followersInput by remember { mutableStateOf("25000") }
    var postsPerWeekInput by remember { mutableStateOf("4.5") }
    var publicBioInput by remember { mutableStateOf("") }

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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Public Competitor Benchmark", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Analyzes permitted Meta Business Discovery fields (when OAuth connected) or publicly visible profile figures you enter. Private accounts are never scraped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Public Instagram Username (e.g. creator_name)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = followersInput,
                            onValueChange = { followersInput = it },
                            label = { Text("Public Followers") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = postsPerWeekInput,
                            onValueChange = { postsPerWeekInput = it },
                            label = { Text("Posts / Week") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = publicBioInput,
                        onValueChange = { publicBioInput = it },
                        label = { Text("Public Bio / Content Focus (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.analyzeCompetitor(
                                handle = handle,
                                manualFollowers = followersInput.toLongOrNull() ?: 10000L,
                                manualPostsPerWeek = postsPerWeekInput.toDoubleOrNull() ?: 3.0,
                                manualBio = publicBioInput,
                                userNiche = activeAccount?.niche ?: "Creator"
                            )
                        },
                        enabled = competitorAiState !is AiOpState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("analyze_competitor_button")
                    ) {
                        if (competitorAiState is AiOpState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Analyze Public Profile")
                        }
                    }
                }
            }
        }

        if (competitorAiState is AiOpState.Error) {
            item {
                Text(competitorAiState.message, color = MaterialTheme.colorScheme.error)
            }
        }

        items(competitors, key = { it.id }) { comp ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                        Column {
                            Text("@${comp.handle}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${formatCompactCount(comp.publicFollowers)} followers • ${comp.postsPerWeek} posts/wk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCompetitorAnalysis(comp.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete benchmark")
                        }
                    }
                    if (comp.categories.isNotEmpty()) {
                        Text(
                            text = "Pillars: ${comp.categories.joinToString(", ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(comp.engagementObservation, style = MaterialTheme.typography.bodySmall)
                    Text("Strategy: ${comp.strategySuggestion}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun StrategySectionCard(
    title: String,
    items: List<String>,
    accent: androidx.compose.ui.graphics.Color
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            }
            items.forEach { entry ->
                Text("• $entry", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
