package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminActivityLog
import com.example.model.AppSettings
import com.example.model.UserProfile
import com.example.ui.components.MetricKpiCard
import com.example.ui.theme.LocalGrowthColors
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: MainViewModel,
    usersState: UiDataState<List<UserProfile>>,
    logsState: UiDataState<List<AdminActivityLog>>,
    globalSettings: AppSettings?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val users = (usersState as? UiDataState.Success)?.data.orEmpty()
    val logs = (logsState as? UiDataState.Success)?.data.orEmpty()
    val growthColors = LocalGrowthColors.current

    Scaffold(
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = { Text("Admin Console") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Users") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Settings") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Audit Logs") })
            }

            when (selectedTab) {
                0 -> {
                    val activeCount = users.count { it.status == "active" }
                    val totalAiCalls = users.sumOf { it.aiCallsCount }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricKpiCard(
                                    label = "Total / Active",
                                    value = "${users.size} / $activeCount",
                                    deltaLabel = "System Healthy",
                                    icon = Icons.Rounded.Groups,
                                    accentColor = growthColors.positive,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricKpiCard(
                                    label = "AI API Calls",
                                    value = totalAiCalls.toString(),
                                    deltaLabel = "Gemini Logic",
                                    icon = Icons.Rounded.AutoAwesome,
                                    accentColor = growthColors.chartViolet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        items(users, key = { it.userId }) { u ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                "AI Calls: ${u.aiCallsCount} • IG Accounts: ${u.connectedAccountsCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Surface(
                                            color = if (u.status == "active") growthColors.positiveContainer else MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = u.status.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("free", "pro", "agency").forEach { tier ->
                                            FilterChip(
                                                selected = u.subscriptionTier == tier,
                                                onClick = { viewModel.adminUpdateUser(u, u.status, tier, u.role) },
                                                label = { Text(tier.uppercase()) }
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Button(
                                            onClick = {
                                                val toggled = if (u.status == "active") "suspended" else "active"
                                                viewModel.adminUpdateUser(u, toggled, u.subscriptionTier, u.role)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(if (u.status == "active") "Suspend" else "Activate")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    var maintenance by remember(globalSettings) { mutableStateOf(globalSettings?.maintenanceMode ?: false) }
                    var demoAllowed by remember(globalSettings) { mutableStateOf(globalSettings?.demoModeAllowed ?: true) }
                    var quotaText by remember(globalSettings) { mutableStateOf((globalSettings?.aiDailyQuotaLimit ?: 100L).toString()) }
                    var bannerText by remember(globalSettings) { mutableStateOf(globalSettings?.announcementBanner ?: "") }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = growthColors.positive)
                                    Spacer(Modifier.width(8.dp))
                                    Text("System Health: Operational", style = MaterialTheme.typography.titleMedium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Maintenance Mode")
                                    Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Allow Safe Demo Mode")
                                    Switch(checked = demoAllowed, onCheckedChange = { demoAllowed = it })
                                }
                                OutlinedTextField(
                                    value = quotaText,
                                    onValueChange = { quotaText = it },
                                    label = { Text("Daily AI Quota Limit per User") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = bannerText,
                                    onValueChange = { bannerText = it },
                                    label = { Text("Global Announcement Banner") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        viewModel.adminUpdateSettings(
                                            maintenance = maintenance,
                                            demoAllowed = demoAllowed,
                                            quota = quotaText.toLongOrNull() ?: 100L,
                                            banner = bannerText
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save System Settings")
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (logs.isEmpty()) {
                            item { Text("No admin activity or error logs recorded yet.") }
                        } else {
                            items(logs, key = { it.id }) { log ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(log.eventType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                        Text("By ${log.adminEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
