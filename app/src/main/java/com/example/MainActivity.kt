package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.SecureTokenVault
import com.example.core.ThemePreferences
import com.example.core.configureAppCheck
import com.example.data.AiGrowthRepository
import com.example.data.GrowthRepository
import com.example.network.MetaGraphApiService
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.GramPulseTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiDataState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent BEFORE rendering Compose UI or creating ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            GramPulseTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(currentUserId = user.uid)
        }
    }
}

private data class NavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun AuthenticatedWorkspace(currentUserId: String) {
    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val metaApi = MetaGraphApiService.create()
                MainViewModel(
                    repository = GrowthRepository(db = db, metaApi = metaApi),
                    aiRepository = AiGrowthRepository(),
                    themePrefs = ThemePreferences(app),
                    tokenVault = SecureTokenVault(app),
                    metaApi = metaApi,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(vm) {
        vm.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val userProfileState by vm.userProfile.collectAsStateWithLifecycle()
    val accountsState by vm.instagramAccounts.collectAsStateWithLifecycle()
    val activeAccount by vm.activeAccount.collectAsStateWithLifecycle()
    val snapshotsState by vm.followerSnapshots.collectAsStateWithLifecycle()
    val postsState by vm.postAnalytics.collectAsStateWithLifecycle()
    val hashtagSavedState by vm.hashtagCollections.collectAsStateWithLifecycle()
    val captionSavedState by vm.savedCaptions.collectAsStateWithLifecycle()
    val calendarState by vm.contentCalendar.collectAsStateWithLifecycle()
    val competitorsState by vm.competitorAnalyses.collectAsStateWithLifecycle()
    val notificationsState by vm.notifications.collectAsStateWithLifecycle()
    val activityState by vm.activityLogs.collectAsStateWithLifecycle()
    val globalSettings by vm.globalSettings.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    val growthAuditState by vm.growthAuditState.collectAsStateWithLifecycle()
    val profileOptState by vm.profileOptState.collectAsStateWithLifecycle()
    val competitorAiState by vm.competitorAiState.collectAsStateWithLifecycle()
    val captionAiState by vm.captionState.collectAsStateWithLifecycle()
    val hashtagAiState by vm.hashtagState.collectAsStateWithLifecycle()
    val plannerIdeasState by vm.plannerIdeasState.collectAsStateWithLifecycle()

    val adminUsersState by vm.adminUsers.collectAsStateWithLifecycle()
    val adminLogsState by vm.adminLogs.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiDataState.Success)?.data
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAdminPanel by remember { mutableStateOf(false) }

    if (showAdminPanel && userProfile?.isAdminRole == true) {
        AdminPanelScreen(
            viewModel = vm,
            usersState = adminUsersState,
            logsState = adminLogsState,
            globalSettings = globalSettings,
            onBack = { showAdminPanel = false }
        )
        return
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val destinations = remember {
        listOf(
            NavDestination("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            NavDestination("Analyze", Icons.Rounded.Insights, Icons.Outlined.Insights),
            NavDestination("AI Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
            NavDestination("Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavDestination("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        destinations.forEachIndexed { index, dest ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        destinations.forEachIndexed { index, dest ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        when (selectedTab) {
                            0 -> DashboardScreen(
                                viewModel = vm,
                                userProfile = userProfile,
                                accountsState = accountsState,
                                activeAccount = activeAccount,
                                snapshotsState = snapshotsState,
                                postsState = postsState,
                                growthAuditState = growthAuditState,
                                globalSettings = globalSettings,
                                onNavigateToAiStudio = { selectedTab = 2 },
                                onNavigateToAnalyze = { selectedTab = 1 }
                            )
                            1 -> AnalyticsScreen(
                                viewModel = vm,
                                activeAccount = activeAccount,
                                snapshotsState = snapshotsState,
                                postsState = postsState,
                                competitorsState = competitorsState,
                                growthAuditState = growthAuditState,
                                profileOptState = profileOptState,
                                competitorAiState = competitorAiState
                            )
                            2 -> AiStudioScreen(
                                viewModel = vm,
                                activeAccount = activeAccount,
                                captionState = captionAiState,
                                hashtagState = hashtagAiState,
                                savedCaptionsState = captionSavedState,
                                savedHashtagsState = hashtagSavedState,
                                onCopiedNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                            3 -> PlannerScreen(
                                viewModel = vm,
                                activeAccount = activeAccount,
                                calendarState = calendarState,
                                plannerIdeasState = plannerIdeasState
                            )
                            4 -> ProfileScreen(
                                viewModel = vm,
                                userProfile = userProfile,
                                themeMode = themeMode,
                                accountsState = accountsState,
                                notificationsState = notificationsState,
                                activityState = activityState,
                                onOpenAdminPanel = { showAdminPanel = true },
                                onSignedOut = {}
                            )
                        }
                    }
                }
            }
        }
    }
}
