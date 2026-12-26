package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PdfReportExporter
import com.example.core.SecureTokenVault
import com.example.core.ThemePreferences
import com.example.data.AiGrowthRepository
import com.example.data.GrowthRepository
import com.example.model.AdminActivityLog
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.CaptionGenerationResult
import com.example.model.CompetitorAnalysis
import com.example.model.CompetitorInsightResult
import com.example.model.ContentCalendarItem
import com.example.model.ContentIdeaSuggestion
import com.example.model.FollowerSnapshot
import com.example.model.GrowthAuditResult
import com.example.model.HashtagCollection
import com.example.model.HashtagGenerationResult
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import com.example.model.ProfileOptimizationResult
import com.example.model.SavedCaption
import com.example.model.UserActivity
import com.example.model.UserProfile
import com.example.network.MetaGraphApiService
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiOpState<out T> {
    data object Idle : AiOpState<Nothing>
    data object Loading : AiOpState<Nothing>
    data class Success<T>(val data: T) : AiOpState<T>
    data class Error(val message: String) : AiOpState<Nothing>
}

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}

class MainViewModel(
    private val repository: GrowthRepository,
    private val aiRepository: AiGrowthRepository,
    private val themePrefs: ThemePreferences,
    private val tokenVault: SecureTokenVault,
    private val metaApi: MetaGraphApiService,
    private val currentUserId: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy = _isActionBusy.asStateFlow()

    // AI tool states
    private val _hashtagState = MutableStateFlow<AiOpState<HashtagGenerationResult>>(AiOpState.Idle)
    val hashtagState: StateFlow<AiOpState<HashtagGenerationResult>> = _hashtagState.asStateFlow()

    private val _captionState = MutableStateFlow<AiOpState<CaptionGenerationResult>>(AiOpState.Idle)
    val captionState: StateFlow<AiOpState<CaptionGenerationResult>> = _captionState.asStateFlow()

    private val _growthAuditState = MutableStateFlow<AiOpState<GrowthAuditResult>>(AiOpState.Idle)
    val growthAuditState: StateFlow<AiOpState<GrowthAuditResult>> = _growthAuditState.asStateFlow()

    private val _profileOptState = MutableStateFlow<AiOpState<ProfileOptimizationResult>>(AiOpState.Idle)
    val profileOptState: StateFlow<AiOpState<ProfileOptimizationResult>> = _profileOptState.asStateFlow()

    private val _competitorAiState = MutableStateFlow<AiOpState<CompetitorInsightResult>>(AiOpState.Idle)
    val competitorAiState: StateFlow<AiOpState<CompetitorInsightResult>> = _competitorAiState.asStateFlow()

    private val _plannerIdeasState = MutableStateFlow<AiOpState<List<ContentIdeaSuggestion>>>(AiOpState.Idle)
    val plannerIdeasState: StateFlow<AiOpState<List<ContentIdeaSuggestion>>> = _plannerIdeasState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { err ->
                Log.w(TAG, "Profile bootstrap warning: ${err.message}")
            }
        }
    }

    private fun <T> Flow<T>.toSafeStateFlow(
        initial: UiDataState<T>,
        label: String
    ): StateFlow<UiDataState<T>> =
        this.map<T, UiDataState<T>> { UiDataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiDataState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val themeMode: StateFlow<ThemeMode> = themePrefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val userProfile: StateFlow<UiDataState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toSafeStateFlow(UiDataState.Loading, "user profile")

    val instagramAccounts: StateFlow<UiDataState<List<InstagramAccount>>> =
        repository.observeInstagramAccounts(currentUserId).toSafeStateFlow(UiDataState.Loading, "Instagram accounts")

    val activeAccount: StateFlow<InstagramAccount?> = combine(
        instagramAccounts,
        themePrefs.activeAccountId
    ) { state, savedId ->
        val list = (state as? UiDataState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == savedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val followerSnapshots: StateFlow<UiDataState<List<FollowerSnapshot>>> =
        repository.observeFollowerSnapshots(currentUserId).toSafeStateFlow(UiDataState.Loading, "follower snapshots")

    val postAnalytics: StateFlow<UiDataState<List<PostAnalytics>>> =
        repository.observePostAnalytics(currentUserId).toSafeStateFlow(UiDataState.Loading, "post analytics")

    val hashtagCollections: StateFlow<UiDataState<List<HashtagCollection>>> =
        repository.observeHashtagCollections(currentUserId).toSafeStateFlow(UiDataState.Loading, "hashtag collections")

    val savedCaptions: StateFlow<UiDataState<List<SavedCaption>>> =
        repository.observeSavedCaptions(currentUserId).toSafeStateFlow(UiDataState.Loading, "saved captions")

    val contentCalendar: StateFlow<UiDataState<List<ContentCalendarItem>>> =
        repository.observeContentCalendar(currentUserId).toSafeStateFlow(UiDataState.Loading, "content calendar")

    val competitorAnalyses: StateFlow<UiDataState<List<CompetitorAnalysis>>> =
        repository.observeCompetitorAnalyses(currentUserId).toSafeStateFlow(UiDataState.Loading, "competitor analyses")

    val notifications: StateFlow<UiDataState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toSafeStateFlow(UiDataState.Loading, "notifications")

    val activityLogs: StateFlow<UiDataState<List<UserActivity>>> =
        repository.observeActivityLogs(currentUserId).toSafeStateFlow(UiDataState.Loading, "activity logs")

    val globalSettings: StateFlow<AppSettings?> = repository.observeGlobalSettings(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @Suppress("OPT_IN_USAGE")
    val adminUsers: StateFlow<UiDataState<List<UserProfile>>> = userProfile
        .flatMapLatest { state ->
            val profile = (state as? UiDataState.Success)?.data
            if (profile?.isAdminRole == true) {
                repository.observeAllUsersAdmin(currentUserId)
                    .map<List<UserProfile>, UiDataState<List<UserProfile>>> { UiDataState.Success(it) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        emit(UiDataState.Error((fsErr ?: error).message ?: "Admin access required"))
                    }
            } else {
                flowOf(UiDataState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiDataState.Loading)

    @Suppress("OPT_IN_USAGE")
    val adminLogs: StateFlow<UiDataState<List<AdminActivityLog>>> = userProfile
        .flatMapLatest { state ->
            val profile = (state as? UiDataState.Success)?.data
            if (profile?.isAdminRole == true) {
                repository.observeAdminLogs(currentUserId)
                    .map<List<AdminActivityLog>, UiDataState<List<AdminActivityLog>>> { UiDataState.Success(it) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        emit(UiDataState.Error((fsErr ?: error).message ?: "Admin logs unavailable"))
                    }
            } else {
                flowOf(UiDataState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiDataState.Loading)

    // --- ACTIONS ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { themePrefs.setThemeMode(mode) }
    }

    fun selectActiveAccount(accountId: String) {
        viewModelScope.launch { themePrefs.setActiveAccountId(accountId) }
    }

    fun updateProfile(displayName: String, niche: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.updateProfileDetails(displayName, niche)
                .onSuccess { _toastEvents.tryEmit("Profile updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to update profile") }
            _isActionBusy.value = false
        }
    }

    fun connectDemoAccount(handle: String, niche: String, bio: String) {
        val settings = globalSettings.value
        if (settings?.demoModeAllowed == false) {
            _toastEvents.tryEmit("Demo Mode is disabled by system administrator.")
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.connectDemoInstagramAccount(handle, niche, bio)
                .onSuccess { id ->
                    themePrefs.setActiveAccountId(id)
                    _toastEvents.tryEmit("Demo Instagram profile connected")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to connect demo account") }
            _isActionBusy.value = false
        }
    }

    fun connectOfficialMetaAccount(igUserId: String, accessToken: String, niche: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.connectOfficialMetaAccount(igUserId, accessToken, niche, tokenVault)
                .onSuccess { id ->
                    themePrefs.setActiveAccountId(id)
                    _toastEvents.tryEmit("Official Meta Graph API account connected")
                }
                .onFailure { _toastEvents.tryEmit("Meta Graph API error: ${it.message}") }
            _isActionBusy.value = false
        }
    }

    fun disconnectAccount(accountId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.disconnectInstagramAccount(accountId, tokenVault)
                .onSuccess { _toastEvents.tryEmit("Instagram account disconnected") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Disconnect failed") }
            _isActionBusy.value = false
        }
    }

    fun generateHashtags(topic: String, niche: String) {
        if (topic.isBlank()) {
            _hashtagState.value = AiOpState.Error("Enter a post topic first.")
            return
        }
        viewModelScope.launch {
            _hashtagState.value = AiOpState.Loading
            aiRepository.generateHashtags(topic.trim(), niche.trim().ifBlank { "Creator" })
                .onSuccess { result ->
                    _hashtagState.value = AiOpState.Success(result)
                    repository.incrementAiCallCounter()
                }
                .onFailure { err ->
                    _hashtagState.value = AiOpState.Error(err.localizedMessage ?: "Hashtag generation failed.")
                }
        }
    }

    fun saveGeneratedHashtags(result: HashtagGenerationResult) {
        viewModelScope.launch {
            repository.saveHashtagCollection(
                topic = result.topic,
                niche = result.niche,
                popular = result.popularTags,
                medium = result.mediumTags,
                nicheTags = result.nicheTags
            ).onSuccess { _toastEvents.tryEmit("Hashtag collection saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Save failed") }
        }
    }

    fun deleteHashtagCollection(id: String) {
        viewModelScope.launch {
            repository.deleteHashtagCollection(id)
                .onSuccess { _toastEvents.tryEmit("Hashtag collection deleted") }
        }
    }

    fun generateCaptions(postType: String, topic: String, tone: String, niche: String) {
        if (topic.isBlank()) {
            _captionState.value = AiOpState.Error("Describe your post or Reel topic first.")
            return
        }
        viewModelScope.launch {
            _captionState.value = AiOpState.Loading
            aiRepository.generateCaptions(postType, topic.trim(), tone, niche.trim().ifBlank { "Creator" })
                .onSuccess { result ->
                    _captionState.value = AiOpState.Success(result)
                    repository.incrementAiCallCounter()
                }
                .onFailure { err ->
                    _captionState.value = AiOpState.Error(err.localizedMessage ?: "Caption generation failed.")
                }
        }
    }

    fun saveCaptionVariant(
        postType: String,
        toneStyle: String,
        topic: String,
        captionBody: String,
        cta: String,
        hashtags: List<String>
    ) {
        viewModelScope.launch {
            repository.saveCaption(postType, toneStyle, topic, captionBody, cta, hashtags)
                .onSuccess { _toastEvents.tryEmit("Caption saved to library") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save caption") }
        }
    }

    fun deleteSavedCaption(id: String) {
        viewModelScope.launch {
            repository.deleteSavedCaption(id)
                .onSuccess { _toastEvents.tryEmit("Caption removed") }
        }
    }

    fun runGrowthAudit(account: InstagramAccount, snapshots: List<FollowerSnapshot>, posts: List<PostAnalytics>) {
        viewModelScope.launch {
            _growthAuditState.value = AiOpState.Loading
            aiRepository.analyzeGrowthAndEngagement(account, snapshots, posts)
                .onSuccess { audit ->
                    _growthAuditState.value = AiOpState.Success(audit)
                    repository.incrementAiCallCounter()
                    repository.createNotification(
                        title = "Daily Organic Tip for @${account.username}",
                        message = audit.dailyActionItem,
                        category = "GROWTH_TIP"
                    )
                }
                .onFailure { err ->
                    _growthAuditState.value = AiOpState.Error(err.localizedMessage ?: "Growth audit failed.")
                }
        }
    }

    fun runProfileOptimization(username: String, bio: String, niche: String, hasPhoto: Boolean) {
        if (username.isBlank()) {
            _profileOptState.value = AiOpState.Error("Enter an Instagram handle to analyze.")
            return
        }
        viewModelScope.launch {
            _profileOptState.value = AiOpState.Loading
            aiRepository.optimizeProfile(username.trim().removePrefix("@"), bio.trim(), niche.trim(), hasPhoto)
                .onSuccess { res ->
                    _profileOptState.value = AiOpState.Success(res)
                    repository.incrementAiCallCounter()
                }
                .onFailure { err ->
                    _profileOptState.value = AiOpState.Error(err.localizedMessage ?: "Profile audit failed.")
                }
        }
    }

    fun analyzeCompetitor(
        handle: String,
        manualFollowers: Long,
        manualPostsPerWeek: Double,
        manualBio: String,
        userNiche: String
    ) {
        val cleanHandle = handle.trim().removePrefix("@")
        if (cleanHandle.isBlank()) {
            _competitorAiState.value = AiOpState.Error("Enter a public Instagram username.")
            return
        }
        viewModelScope.launch {
            _competitorAiState.value = AiOpState.Loading
            var resolvedFollowers = manualFollowers
            var resolvedPostsPerWeek = manualPostsPerWeek
            var resolvedBio = manualBio
            var source = "PUBLIC_ESTIMATE_MANUAL"

            // If connected via official OAuth, try Meta Business Discovery for public business/creator profiles
            val currentAcc = activeAccount.value
            val token = currentAcc?.let { tokenVault.getToken(it.id) }
            if (currentAcc != null && currentAcc.connectionMode == "OAUTH" && !token.isNullOrBlank()) {
                runCatching {
                    val fields = "business_discovery.username($cleanHandle){username,biography,followers_count,media_count,media.limit(6){like_count,comments_count,media_type,timestamp}}"
                    val wrapper = metaApi.discoverPublicBusinessAccount(
                        igUserId = currentAcc.igUserId,
                        fields = fields,
                        accessToken = token
                    )
                    wrapper.businessDiscovery?.let { bd ->
                        resolvedFollowers = bd.followersCount
                        resolvedBio = bd.biography ?: resolvedBio
                        resolvedPostsPerWeek = (bd.media?.data?.size ?: 4).toDouble().coerceAtLeast(1.0)
                        source = "META_BUSINESS_DISCOVERY"
                    }
                }
            }

            aiRepository.analyzePublicCompetitor(
                handle = cleanHandle,
                publicFollowers = resolvedFollowers,
                postsPerWeek = resolvedPostsPerWeek,
                publicBio = resolvedBio,
                userNiche = userNiche.ifBlank { "Creator" }
            ).onSuccess { insight ->
                _competitorAiState.value = AiOpState.Success(insight)
                repository.incrementAiCallCounter()
                repository.saveCompetitorAnalysis(
                    CompetitorAnalysis(
                        userId = currentUserId,
                        handle = cleanHandle,
                        publicFollowers = resolvedFollowers,
                        postsPerWeek = resolvedPostsPerWeek,
                        categories = insight.categories,
                        engagementObservation = insight.engagementObservation,
                        strategySuggestion = insight.strategySuggestion,
                        dataSource = source
                    )
                )
            }.onFailure { err ->
                _competitorAiState.value = AiOpState.Error(err.localizedMessage ?: "Competitor analysis failed.")
            }
        }
    }

    fun deleteCompetitorAnalysis(id: String) {
        viewModelScope.launch {
            repository.deleteCompetitorAnalysis(id)
                .onSuccess { _toastEvents.tryEmit("Competitor benchmark removed") }
        }
    }

    fun generatePlannerIdeas(niche: String) {
        viewModelScope.launch {
            _plannerIdeasState.value = AiOpState.Loading
            aiRepository.generatePlannerIdeas(niche.ifBlank { "Creator" })
                .onSuccess { ideas ->
                    _plannerIdeasState.value = AiOpState.Success(ideas)
                    repository.incrementAiCallCounter()
                }
                .onFailure { err ->
                    _plannerIdeasState.value = AiOpState.Error(err.localizedMessage ?: "Failed to generate content ideas.")
                }
        }
    }

    fun saveCalendarItem(item: ContentCalendarItem) {
        viewModelScope.launch {
            repository.saveCalendarItem(item)
                .onSuccess { _toastEvents.tryEmit("Saved to Content Planner") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save planner item") }
        }
    }

    fun deleteCalendarItem(id: String) {
        viewModelScope.launch {
            repository.deleteCalendarItem(id)
                .onSuccess { _toastEvents.tryEmit("Planner entry deleted") }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun exportAnalyticsPdf(context: Context) {
        val account = activeAccount.value
        if (account == null) {
            _toastEvents.tryEmit("Connect an Instagram or Demo account before exporting PDF.")
            return
        }
        val snapshots = (followerSnapshots.value as? UiDataState.Success)?.data
            ?.filter { it.accountId == account.id }.orEmpty()
        val posts = (postAnalytics.value as? UiDataState.Success)?.data
            ?.filter { it.accountId == account.id }.orEmpty()
        val auditText = (_growthAuditState.value as? AiOpState.Success)?.data?.let {
            "${it.trendSummary}\nAction: ${it.dailyActionItem}"
        }

        PdfReportExporter.exportAnalyticsPdf(context, account, snapshots, posts, auditText)
            .onSuccess { uri ->
                viewModelScope.launch {
                    repository.recordUserActivity(currentUserId, "Exported PDF", "Exported analytics report for @${account.username}")
                }
                PdfReportExporter.sharePdfUri(context, uri, account.username)
            }
            .onFailure { _toastEvents.tryEmit("PDF export failed: ${it.message}") }
    }

    fun adminUpdateUser(target: UserProfile, status: String, tier: String, role: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.adminUpdateUser(target.userId, target.email, status, tier, role)
                .onSuccess { _toastEvents.tryEmit("Updated ${target.displayName}") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Admin update failed") }
            _isActionBusy.value = false
        }
    }

    fun adminUpdateSettings(maintenance: Boolean, demoAllowed: Boolean, quota: Long, banner: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.adminUpdateGlobalSettings(maintenance, demoAllowed, quota, banner)
                .onSuccess { _toastEvents.tryEmit("System settings saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Settings update failed") }
            _isActionBusy.value = false
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
