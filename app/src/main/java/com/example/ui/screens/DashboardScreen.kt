package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppSettings
import com.example.model.FollowerSnapshot
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import com.example.model.UserProfile
import com.example.network.MetaOAuthHelper
import com.example.ui.components.FollowerGrowthLineChart
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.ReachPerformanceBarChart
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.LocalGrowthColors
import com.example.viewmodel.AiOpState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    userProfile: UserProfile?,
    accountsState: UiDataState<List<InstagramAccount>>,
    activeAccount: InstagramAccount?,
    snapshotsState: UiDataState<List<FollowerSnapshot>>,
    postsState: UiDataState<List<PostAnalytics>>,
    growthAuditState: AiOpState<com.example.model.GrowthAuditResult>,
    globalSettings: AppSettings?,
    onNavigateToAiStudio: () -> Unit,
    onNavigateToAnalyze: () -> Unit
) {
    val context = LocalContext.current
    val growthColors = LocalGrowthColors.current
    var showConnectDialog by remember { mutableStateOf(false) }
    var chartWindowDays by remember { mutableIntStateOf(14) } // 7 or 14/30

    val accounts = (accountsState as? UiDataState.Success)?.data.orEmpty()
    val allSnapshots = (snapshotsState as? UiDataState.Success)?.data.orEmpty()
    val allPosts = (postsState as? UiDataState.Success)?.data.orEmpty()

    val accountSnapshots = remember(allSnapshots, activeAccount, chartWindowDays) {
        val list = if (activeAccount != null) allSnapshots.filter { it.accountId == activeAccount.id } else emptyList()
        if (chartWindowDays == 7) list.takeLast(7) else list
    }
    val accountPosts = remember(allPosts, activeAccount) {
        if (activeAccount != null) allPosts.filter { it.accountId == activeAccount.id } else emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Optional Admin Announcement Banner
        val banner = globalSettings?.announcementBanner?.takeIf { it.isNotBlank() }
        if (banner != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Announcement",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Account Switcher & Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, ${userProfile?.displayName ?: "Creator"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Organic Audience & Engagement Overview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showConnectDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("connect_ig_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Connect")
                }
            }
        }

        if (accounts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        val selected = acc.id == activeAccount?.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectActiveAccount(acc.id) },
                            label = {
                                Text("@${acc.username} (${acc.connectionMode})")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Empty State when no IG Account connected yet
        if (activeAccount == null) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            val previewPainter = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_hero_growth_banner)
                            } else null
                            AsyncImage(
                                model = R.drawable.img_hero_growth_banner,
                                contentDescription = "Connect Instagram workspace banner",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xCC130F28))
                                        )
                                    )
                            )
                            Text(
                                text = "Connect an Instagram Professional account or explore Safe Demo Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            )
                        }
                        Text(
                            text = "GramPulse never asks for your Instagram password. Use official Meta OAuth / Graph API tokens or launch Demo Mode with realistic sample metrics to test AI captions, hashtags, and growth analytics right away.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.connectDemoAccount(
                                        handle = "studio_${userProfile?.displayName?.lowercase(Locale.US)?.replace(" ", "_") ?: "creator"}",
                                        niche = userProfile?.niche ?: "Travel & Photography",
                                        bio = ""
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("launch_demo_mode_button")
                            ) {
                                Text("Try Demo Mode")
                            }
                            OutlinedButton(
                                onClick = { showConnectDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Meta OAuth")
                            }
                        }
                    }
                }
            }
        } else {
            // Active Connected Account Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val avatarPreview = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_creator_avatar)
                        } else null
                        AsyncImage(
                            model = activeAccount.profilePictureUrl.ifBlank { R.drawable.img_creator_avatar },
                            contentDescription = "Instagram profile picture",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "@${activeAccount.username}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (activeAccount.connectionMode == "OAUTH") {
                                        growthColors.positiveContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (activeAccount.connectionMode == "OAUTH") "LIVE API" else "DEMO MODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeAccount.connectionMode == "OAUTH") {
                                            growthColors.positive
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = activeAccount.niche,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${activeAccount.mediaCount} posts  •  ${activeAccount.followingCount} following",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.exportAnalyticsPdf(context) },
                            modifier = Modifier.testTag("export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Export analytics PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // KPI Grid (2x2)
            item {
                val weeklyGain = accountSnapshots.takeLast(7).sumOf { it.netGain }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricKpiCard(
                            label = "Followers",
                            value = formatCompactCount(activeAccount.followersCount),
                            deltaLabel = if (weeklyGain >= 0) "+$weeklyGain this week" else "$weeklyGain this week",
                            icon = Icons.Rounded.Groups,
                            accentColor = growthColors.chartCoral,
                            modifier = Modifier.weight(1f)
                        )
                        MetricKpiCard(
                            label = "Engagement Rate",
                            value = String.format(Locale.US, "%.2f%%", activeAccount.engagementRate),
                            deltaLabel = "Organic benchmark",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = growthColors.positive,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricKpiCard(
                            label = "30d Reach",
                            value = formatCompactCount(activeAccount.reach30d),
                            deltaLabel = "${formatCompactCount(activeAccount.impressions30d)} impressions",
                            icon = Icons.Rounded.RemoveRedEye,
                            accentColor = growthColors.chartViolet,
                            modifier = Modifier.weight(1f)
                        )
                        MetricKpiCard(
                            label = "Profile Visits",
                            value = formatCompactCount(activeAccount.profileVisits30d),
                            deltaLabel = "Last 28-30 days",
                            icon = Icons.Rounded.TouchApp,
                            accentColor = growthColors.chartAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Follower Growth Chart Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Follower Growth Trend",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (chartWindowDays == 7) "Weekly trajectory" else "Bi-weekly / Monthly view",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = chartWindowDays == 7,
                                    onClick = { chartWindowDays = 7 },
                                    label = { Text("7D") }
                                )
                                FilterChip(
                                    selected = chartWindowDays == 14,
                                    onClick = { chartWindowDays = 14 },
                                    label = { Text("14D+") }
                                )
                            }
                        }
                        FollowerGrowthLineChart(snapshots = accountSnapshots)
                    }
                }
            }

            // Weekly Reach Chart Card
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
                        Text(
                            text = "Daily Reach Performance",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ReachPerformanceBarChart(snapshots = accountSnapshots)
                    }
                }
            }

            // Daily Growth Recommendation & Best Time to Post
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Daily AI Growth Coach",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.runGrowthAudit(activeAccount, accountSnapshots, accountPosts)
                                },
                                enabled = growthAuditState !is AiOpState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("run_growth_audit_button")
                            ) {
                                if (growthAuditState is AiOpState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Analyze Now")
                                }
                            }
                        }

                        when (growthAuditState) {
                            is AiOpState.Idle -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Tap Analyze Now to get tailored organic growth moves, top-content drivers, and best posting times powered by Gemini.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is AiOpState.Loading -> {
                                Text(
                                    text = "Evaluating follower velocity, Reel vs Carousel retention, and niche timing...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is AiOpState.Error -> {
                                Text(
                                    text = growthAuditState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is AiOpState.Success -> {
                                val data = growthAuditState.data
                                Text(
                                    text = data.dailyActionItem,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = data.trendSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Best Times: ${data.bestPostingTimes.joinToString("  •  ")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = onNavigateToAnalyze) {
                                        Text("Full Audit")
                                    }
                                    TextButton(onClick = onNavigateToAiStudio) {
                                        Text("Draft Caption")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConnectDialog) {
        ConnectInstagramDialog(
            demoAllowed = globalSettings?.demoModeAllowed ?: true,
            onDismiss = { showConnectDialog = false },
            onConnectDemo = { handle, niche, bio ->
                viewModel.connectDemoAccount(handle, niche, bio)
                showConnectDialog = false
            },
            onConnectOfficial = { igId, token, niche ->
                viewModel.connectOfficialMetaAccount(igId, token, niche)
                showConnectDialog = false
            },
            onLaunchOAuthBrowser = {
                val url = MetaOAuthHelper.buildAuthorizationUrl(state = userProfile?.userId ?: "grampulse")
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(intent)
            }
        )
    }
}

@Composable
fun ConnectInstagramDialog(
    demoAllowed: Boolean,
    onDismiss: () -> Unit,
    onConnectDemo: (handle: String, niche: String, bio: String) -> Unit,
    onConnectOfficial: (igUserId: String, token: String, niche: String) -> Unit,
    onLaunchOAuthBrowser: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(if (demoAllowed) 0 else 1) }
    var demoHandle by remember { mutableStateOf("atelier_roam") }
    var demoNiche by remember { mutableStateOf("Travel & Visual Storytelling") }
    var demoBio by remember { mutableStateOf("Capturing slow travel, cafe light & smartphone filmmaking. New Reel every Tue/Thu.") }

    var igUserId by remember { mutableStateOf("") }
    var accessToken by remember { mutableStateOf("") }
    var officialNiche by remember { mutableStateOf("Creator & Brand") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Connect Instagram", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        enabled = demoAllowed,
                        text = { Text("Demo Mode") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Meta OAuth API") }
                    )
                }

                if (selectedTab == 0) {
                    Text(
                        text = "Safe Demo Mode creates realistic 14-day analytics, posts, and insights without touching Instagram servers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = demoHandle,
                        onValueChange = { demoHandle = it },
                        label = { Text("Demo Instagram Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = demoNiche,
                        onValueChange = { demoNiche = it },
                        label = { Text("Account Niche") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = demoBio,
                        onValueChange = { demoBio = it },
                        label = { Text("Sample Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Official Meta Instagram Graph API (Professional/Creator accounts). Tokens are encrypted locally via Android Keystore—passwords are never collected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (MetaOAuthHelper.isMetaAppConfigured) {
                        OutlinedButton(
                            onClick = onLaunchOAuthBrowser,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Authorize via Meta OAuth")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Tip: Add META_APP_ID in AI Studio Secrets for 1-tap Meta OAuth browser sign-in, or paste your Meta Graph API User ID & User Token below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = igUserId,
                        onValueChange = { igUserId = it },
                        label = { Text("Instagram Business Account ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accessToken,
                        onValueChange = { accessToken = it },
                        label = { Text("Graph API OAuth Access Token") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = officialNiche,
                        onValueChange = { officialNiche = it },
                        label = { Text("Content Niche") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == 0) {
                        onConnectDemo(demoHandle, demoNiche, demoBio)
                    } else {
                        onConnectOfficial(igUserId, accessToken, officialNiche)
                    }
                },
                enabled = if (selectedTab == 0) demoAllowed else (igUserId.isNotBlank() && accessToken.isNotBlank())
            ) {
                Text(if (selectedTab == 0) "Create Demo Account" else "Connect & Sync")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
