package com.example.data

import android.content.Context
import com.example.R
import com.example.core.GrowthAnalyticsCalculator
import com.example.core.OperationType
import com.example.core.SecureTokenVault
import com.example.core.handleFirestoreError
import com.example.model.AdminActivityLog
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.CompetitorAnalysis
import com.example.model.ContentCalendarItem
import com.example.model.FollowerSnapshot
import com.example.model.HashtagCollection
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import com.example.model.SavedCaption
import com.example.model.UserActivity
import com.example.model.UserProfile
import com.example.network.MetaGraphApiService
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class GrowthRepository(
    private val db: FirebaseFirestore,
    private val metaApi: MetaGraphApiService = MetaGraphApiService.create(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> safeCollectionFlow(
        path: String,
        expectedUid: String,
        queryFlow: Flow<List<T>>
    ): Flow<List<T>> = flow {
        emitAll(
            queryFlow.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeInstagramAccounts(userId: String): Flow<List<InstagramAccount>> =
        safeCollectionFlow(
            "users/$userId/instagram_accounts",
            userId,
            db.collection("users").document(userId).collection("instagram_accounts")
                .snapshots()
                .map { it.toObjects(InstagramAccount::class.java, ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeFollowerSnapshots(userId: String): Flow<List<FollowerSnapshot>> =
        safeCollectionFlow(
            "users/$userId/follower_snapshots",
            userId,
            db.collection("users").document(userId).collection("follower_snapshots")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowerSnapshot::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateLabel }
                }
        )

    fun observePostAnalytics(userId: String): Flow<List<PostAnalytics>> =
        safeCollectionFlow(
            "users/$userId/post_analytics",
            userId,
            db.collection("users").document(userId).collection("post_analytics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostAnalytics::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.engagementRate }
                }
        )

    fun observeHashtagCollections(userId: String): Flow<List<HashtagCollection>> =
        safeCollectionFlow(
            "users/$userId/hashtag_collections",
            userId,
            db.collection("users").document(userId).collection("hashtag_collections")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HashtagCollection::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeSavedCaptions(userId: String): Flow<List<SavedCaption>> =
        safeCollectionFlow(
            "users/$userId/saved_captions",
            userId,
            db.collection("users").document(userId).collection("saved_captions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedCaption::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeContentCalendar(userId: String): Flow<List<ContentCalendarItem>> =
        safeCollectionFlow(
            "users/$userId/content_calendar",
            userId,
            db.collection("users").document(userId).collection("content_calendar")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentCalendarItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledDate }
                }
        )

    fun observeCompetitorAnalyses(userId: String): Flow<List<CompetitorAnalysis>> =
        safeCollectionFlow(
            "users/$userId/competitor_analyses",
            userId,
            db.collection("users").document(userId).collection("competitor_analyses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompetitorAnalysis::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        safeCollectionFlow(
            "users/$userId/notifications",
            userId,
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeActivityLogs(userId: String): Flow<List<UserActivity>> =
        safeCollectionFlow(
            "users/$userId/activity_logs",
            userId,
            db.collection("users").document(userId).collection("activity_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserActivity::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeGlobalSettings(userId: String): Flow<AppSettings?> = flow {
        val path = "app_settings/global"
        emitAll(
            db.collection("app_settings").document("global")
                .snapshots()
                .map { it.toObject(AppSettings::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError?.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        emit(null)
                    } else {
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(ex, OperationType.GET, path)
                        }
                        emit(null)
                    }
                }
        )
    }

    fun observeAllUsersAdmin(userId: String): Flow<List<UserProfile>> =
        safeCollectionFlow(
            "users",
            userId,
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    fun observeAdminLogs(userId: String): Flow<List<AdminActivityLog>> =
        safeCollectionFlow(
            "admin_logs",
            userId,
            db.collection("admin_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminActivityLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser!!
                val email = (user.email ?: "creator@grampulse.app").trim().lowercase(Locale.US).take(150)
                val displayName = (user.displayName ?: email.substringBefore("@"))
                    .trim()
                    .ifBlank { "Creator" }
                    .take(80)
                val isBootstrappedAdmin = user.isEmailVerified && email == "biswoprakash337@gmail.com"
                val role = if (isBootstrappedAdmin) "admin" else "creator"

                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "niche" to "Lifestyle & Visual Storytelling",
                    "role" to role,
                    "status" to "active",
                    "subscriptionTier" to "free",
                    "aiCallsCount" to 0L,
                    "connectedAccountsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                recordUserActivity(uid, "Account Created", "Signed in with Google and initialized workspace")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(displayName: String, niche: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val cleanNiche = niche.trim().take(80)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "niche" to cleanNiche,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordUserActivity(uid, "Profile Updated", "Updated creator name and niche")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementAiCallCounter(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "aiCallsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun connectDemoInstagramAccount(
        handle: String,
        niche: String,
        bio: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val accountId = "demo_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/instagram_accounts/$accountId"
        return try {
            val cleanHandle = handle.trim().removePrefix("@").ifBlank { "studio_grampulse" }.take(60)
            val cleanNiche = niche.trim().ifBlank { "Travel & Photography" }.take(80)
            val cleanBio = bio.trim().ifBlank {
                "Visual storyteller sharing daily light, creator workflows & travel reels. New guide below!"
            }.take(500)

            val seed = GrowthAnalyticsCalculator.demoSeedData()
            val batch = db.batch()
            val accountRef = db.collection("users").document(uid)
                .collection("instagram_accounts").document(accountId)

            batch.set(
                accountRef,
                mapOf(
                    "userId" to uid,
                    "igUserId" to "demo_$cleanHandle",
                    "username" to cleanHandle,
                    "displayName" to cleanHandle.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    "bio" to cleanBio,
                    "niche" to cleanNiche,
                    "profilePictureUrl" to "",
                    "connectionMode" to "DEMO",
                    "connectionStatus" to "CONNECTED",
                    "followersCount" to seed.finalFollowers,
                    "followingCount" to 428L,
                    "mediaCount" to 146L,
                    "reach30d" to 84200L,
                    "impressions30d" to 128400L,
                    "profileVisits30d" to 3640L,
                    "engagementRate" to seed.baselineEngagementRate,
                    "tokenExpiresAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Seed 14-day organic growth snapshots
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val gains = seed.dailyGains
            var runningFollowers = seed.initialFollowers
            for (i in gains.indices) {
                val snapCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -(gains.size - 1 - i)) }
                runningFollowers += gains[i]
                val snapId = "snap_${accountId}_$i"
                val snapRef = db.collection("users").document(uid)
                    .collection("follower_snapshots").document(snapId)
                batch.set(
                    snapRef,
                    mapOf(
                        "userId" to uid,
                        "accountId" to accountId,
                        "dateLabel" to fmt.format(snapCal.time),
                        "followers" to runningFollowers,
                        "netGain" to gains[i],
                        "reach" to 4200L + (gains[i] * 38L),
                        "impressions" to 6400L + (gains[i] * 52L),
                        "engagementRate" to (4.1 + (i % 5) * 0.42),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Seed 6 sample posts for Engagement Analyzer
            val samplePosts = listOf(
                Triple("Morning coffee & golden hour behind the scenes reel", "REEL", 920L to 74L),
                Triple("5 composition rules I wish I knew sooner (Carousel)", "CAROUSEL", 785L to 58L),
                Triple("Weekend street walk — color grading breakdown", "REEL", 1140L to 96L),
                Triple("Minimal desk setup for creators in 2026", "IMAGE", 412L to 29L),
                Triple("How I batch 7 Reels in 3 hours without burnout", "CAROUSEL", 860L to 83L),
                Triple("Sunset timelapse from the rooftop", "REEL", 640L to 41L)
            )
            samplePosts.forEachIndexed { idx, (caption, type, stats) ->
                val (likes, comments) = stats
                val saves = (likes * 0.24).toLong()
                val shares = (likes * 0.14).toLong()
                val reach = likes * 14L
                val er = GrowthAnalyticsCalculator.computePostEngagementRate(likes, comments, saves, shares, reach)
                val postRef = db.collection("users").document(uid)
                    .collection("post_analytics").document("post_${accountId}_$idx")
                batch.set(
                    postRef,
                    mapOf(
                        "userId" to uid,
                        "accountId" to accountId,
                        "captionSnippet" to caption,
                        "mediaType" to type,
                        "likes" to likes,
                        "comments" to comments,
                        "saves" to saves,
                        "shares" to shares,
                        "reach" to reach,
                        "engagementRate" to er,
                        "postedAtLabel" to "${idx + 2}d ago",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Seed initial growth notification
            val notifRef = db.collection("users").document(uid)
                .collection("notifications").document("notif_${UUID.randomUUID().toString().take(8)}")
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Demo Mode Active for @$cleanHandle",
                    "message" to "Sample insights are loaded safely. Connect a Meta Professional OAuth token anytime in Profile to sync live Graph API data.",
                    "category" to "SYSTEM",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "connectedAccountsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            recordUserActivity(uid, "Connected Demo IG", "Connected @$cleanHandle in safe Demo Mode")
            Result.success(accountId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun connectOfficialMetaAccount(
        igUserId: String,
        accessToken: String,
        niche: String,
        tokenVault: SecureTokenVault
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanIgId = igUserId.trim()
        val cleanToken = accessToken.trim()
        val accountId = "meta_${cleanIgId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
        val path = "users/$uid/instagram_accounts/$accountId"
        return try {
            require(cleanIgId.isNotEmpty() && cleanToken.isNotEmpty()) {
                "Instagram Business User ID and OAuth Access Token are required."
            }
            val existingAccountSnap = runCatching {
                db.collection("users").document(uid)
                    .collection("instagram_accounts").document(accountId).get().await()
            }.getOrNull()
            val previousFollowers = existingAccountSnap?.getLong("followersCount")
            val isFirstConnection = existingAccountSnap?.exists() != true

            val profile = metaApi.getAccountProfile(igUserId = cleanIgId, accessToken = cleanToken)
            val media = runCatching {
                metaApi.getRecentMedia(igUserId = cleanIgId, accessToken = cleanToken)
            }.getOrNull()?.data.orEmpty()
            val insights = runCatching {
                metaApi.getAccountInsights(igUserId = cleanIgId, accessToken = cleanToken)
            }.getOrNull()?.data.orEmpty()

            val reach = insights.firstOrNull { it.name == "reach" }?.values?.sumOf { it.value }
                ?: (profile.followersCount * 2L)
            val impressions = insights.firstOrNull { it.name == "impressions" }?.values?.sumOf { it.value }
                ?: (reach * 1.4).toLong()
            val profileViews = insights.firstOrNull { it.name == "profile_views" }?.values?.sumOf { it.value }
                ?: (profile.followersCount * 0.08).toLong()

            val totalInteractions = media.sumOf { it.likeCount + it.commentsCount }
            val avgEngagement = GrowthAnalyticsCalculator.computeAccountEngagementRate(
                totalInteractionsAcrossMedia = totalInteractions,
                mediaCount = media.size,
                followersCount = profile.followersCount
            )
            val dailyNetGain = GrowthAnalyticsCalculator.computeOAuthNetGain(previousFollowers, profile.followersCount)

            // Encrypt and store token locally in Android Keystore vault (never in Firestore!)
            tokenVault.saveToken(accountId, cleanToken)

            val batch = db.batch()
            val accountRef = db.collection("users").document(uid)
                .collection("instagram_accounts").document(accountId)

            batch.set(
                accountRef,
                mapOf(
                    "userId" to uid,
                    "igUserId" to profile.id.ifBlank { cleanIgId },
                    "username" to profile.username.take(60),
                    "displayName" to (profile.name ?: profile.username).take(100),
                    "bio" to (profile.biography ?: "").take(500),
                    "niche" to niche.trim().ifBlank { "Creator" }.take(80),
                    "profilePictureUrl" to (profile.profilePictureUrl ?: "").take(600),
                    "connectionMode" to "OAUTH",
                    "connectionStatus" to "CONNECTED",
                    "followersCount" to profile.followersCount,
                    "followingCount" to profile.followsCount,
                    "mediaCount" to profile.mediaCount,
                    "reach30d" to reach,
                    "impressions30d" to impressions,
                    "profileVisits30d" to profileViews,
                    "engagementRate" to avgEngagement,
                    "tokenExpiresAtMillis" to (System.currentTimeMillis() + 60L * 24L * 3600L * 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val todayLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
            batch.set(
                db.collection("users").document(uid)
                    .collection("follower_snapshots").document("snap_${accountId}_$todayLabel"),
                mapOf(
                    "userId" to uid,
                    "accountId" to accountId,
                    "dateLabel" to todayLabel,
                    "followers" to profile.followersCount,
                    "netGain" to dailyNetGain,
                    "reach" to reach,
                    "impressions" to impressions,
                    "engagementRate" to avgEngagement,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            media.take(10).forEachIndexed { idx, item ->
                val mappedType = when (item.mediaType.uppercase(Locale.US)) {
                    "VIDEO", "REELS" -> "REEL"
                    "CAROUSEL_ALBUM" -> "CAROUSEL"
                    else -> "IMAGE"
                }
                val itemReach = (profile.followersCount.coerceAtLeast(100L) * 0.6).toLong()
                val er = (((item.likeCount + item.commentsCount).toDouble() / itemReach) * 100.0)
                    .coerceIn(0.0, 100.0)
                batch.set(
                    db.collection("users").document(uid)
                        .collection("post_analytics").document("post_${accountId}_$idx"),
                    mapOf(
                        "userId" to uid,
                        "accountId" to accountId,
                        "captionSnippet" to (item.caption ?: "Instagram $mappedType").take(300),
                        "mediaType" to mappedType,
                        "likes" to item.likeCount,
                        "comments" to item.commentsCount,
                        "saves" to 0L,
                        "shares" to 0L,
                        "reach" to itemReach,
                        "engagementRate" to er,
                        "postedAtLabel" to (item.timestamp?.take(10) ?: "Recent"),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (isFirstConnection) {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "connectedAccountsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            recordUserActivity(uid, "Connected Meta OAuth", "Connected @${profile.username} via Meta Graph API")
            Result.success(accountId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun disconnectInstagramAccount(accountId: String, tokenVault: SecureTokenVault): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/instagram_accounts/$accountId"
        return try {
            tokenVault.clearToken(accountId)
            val batch = db.batch()
            batch.delete(
                db.collection("users").document(uid)
                    .collection("instagram_accounts").document(accountId)
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "connectedAccountsCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            recordUserActivity(uid, "Disconnected Account", "Disconnected Instagram account $accountId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHashtagCollection(
        topic: String,
        niche: String,
        popular: List<String>,
        medium: List<String>,
        nicheTags: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "ht_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$uid/hashtag_collections/$docId"
        return try {
            db.collection("users").document(uid)
                .collection("hashtag_collections").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "topic" to topic.trim().ifBlank { "General" }.take(120),
                        "niche" to niche.trim().take(80),
                        "popularTags" to popular.take(30),
                        "mediumTags" to medium.take(30),
                        "nicheTags" to nicheTags.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordUserActivity(uid, "Saved Hashtags", "Saved hashtag set for \"$topic\"")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHashtagCollection(collectionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/hashtag_collections/$collectionId"
        return try {
            db.collection("users").document(uid)
                .collection("hashtag_collections").document(collectionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCaption(
        postType: String,
        toneStyle: String,
        topic: String,
        captionText: String,
        callToAction: String,
        hashtags: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "cap_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$uid/saved_captions/$docId"
        return try {
            db.collection("users").document(uid)
                .collection("saved_captions").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "postType" to postType.trim().ifBlank { "Post" }.take(40),
                        "toneStyle" to toneStyle.trim().ifBlank { "Authentic" }.take(40),
                        "topic" to topic.trim().ifBlank { "Topic" }.take(160),
                        "captionText" to captionText.trim().take(2500),
                        "callToAction" to callToAction.trim().take(300),
                        "hashtags" to hashtags.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordUserActivity(uid, "Saved Caption", "Saved $postType caption for \"$topic\"")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedCaption(captionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/saved_captions/$captionId"
        return try {
            db.collection("users").document(uid)
                .collection("saved_captions").document(captionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCalendarItem(item: ContentCalendarItem): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = item.id.isBlank()
        val docId = if (isNew) "plan_${UUID.randomUUID().toString().take(12)}" else item.id
        val path = "users/$uid/content_calendar/$docId"
        return try {
            val cleanTitle = item.title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Title is required." }
            val cleanType = item.contentType.takeIf { it in listOf("REEL", "CAROUSEL", "POST", "STORY") } ?: "REEL"
            val cleanStatus = item.status.takeIf { it in listOf("IDEA", "DRAFT", "SCHEDULED", "PUBLISHED") } ?: "IDEA"
            val cleanDate = item.scheduledDate.trim().ifBlank {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
            }.take(20)
            val cleanTime = item.scheduledTime.trim().ifBlank { "18:00" }.take(10)

            val docRef = db.collection("users").document(uid)
                .collection("content_calendar").document(docId)

            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "accountId" to item.accountId.take(128),
                        "title" to cleanTitle,
                        "contentType" to cleanType,
                        "scheduledDate" to cleanDate,
                        "scheduledTime" to cleanTime,
                        "draftCaption" to item.draftCaption.trim().take(2500),
                        "hashtagsText" to item.hashtagsText.trim().take(800),
                        "status" to cleanStatus,
                        "reminderEnabled" to item.reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (item.reminderEnabled) {
                    createNotification(
                        title = "Reminder Set: $cleanTitle",
                        message = "Scheduled $cleanType for $cleanDate at $cleanTime.",
                        category = "REMINDER"
                    )
                }
                recordUserActivity(uid, "Scheduled Content", "Added \"$cleanTitle\" ($cleanType) for $cleanDate")
            } else {
                docRef.update(
                    mapOf(
                        "accountId" to item.accountId.take(128),
                        "title" to cleanTitle,
                        "contentType" to cleanType,
                        "scheduledDate" to cleanDate,
                        "scheduledTime" to cleanTime,
                        "draftCaption" to item.draftCaption.trim().take(2500),
                        "hashtagsText" to item.hashtagsText.trim().take(800),
                        "status" to cleanStatus,
                        "reminderEnabled" to item.reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordUserActivity(uid, "Updated Planner Item", "Updated \"$cleanTitle\" status to $cleanStatus")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarItem(itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/content_calendar/$itemId"
        return try {
            db.collection("users").document(uid)
                .collection("content_calendar").document(itemId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCompetitorAnalysis(analysis: CompetitorAnalysis): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "comp_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$uid/competitor_analyses/$docId"
        return try {
            val cleanHandle = analysis.handle.trim().removePrefix("@").take(60)
            require(cleanHandle.isNotEmpty()) { "Competitor handle is required." }
            db.collection("users").document(uid)
                .collection("competitor_analyses").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "handle" to cleanHandle,
                        "publicFollowers" to analysis.publicFollowers.coerceAtLeast(0L),
                        "postsPerWeek" to analysis.postsPerWeek.coerceIn(0.0, 200.0),
                        "categories" to analysis.categories.take(10),
                        "engagementObservation" to analysis.engagementObservation.take(600),
                        "strategySuggestion" to analysis.strategySuggestion.take(1500),
                        "dataSource" to analysis.dataSource,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recordUserActivity(uid, "Competitor Analyzed", "Analyzed public profile @$cleanHandle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompetitorAnalysis(analysisId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/competitor_analyses/$analysisId"
        return try {
            db.collection("users").document(uid)
                .collection("competitor_analyses").document(analysisId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createNotification(title: String, message: String, category: String = "GROWTH_TIP"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "notif_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$uid/notifications/$docId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(140),
                        "message" to message.trim().take(600),
                        "category" to (category.takeIf { it in listOf("REMINDER", "GROWTH_TIP", "SYSTEM") } ?: "GROWTH_TIP"),
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordUserActivity(userId: String, action: String, detail: String): Result<Unit> {
        val docId = "act_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/activity_logs/$docId"
        return try {
            db.collection("users").document(userId)
                .collection("activity_logs").document(docId)
                .set(
                    mapOf(
                        "userId" to userId,
                        "action" to action.trim().take(100),
                        "detail" to detail.trim().take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun adminUpdateUser(
        targetUid: String,
        targetEmail: String,
        newStatus: String,
        newTier: String,
        newRole: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val adminEmail = auth.currentUser?.email ?: "admin@grampulse.app"
        val path = "users/$targetUid"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "status" to newStatus,
                    "subscriptionTier" to newTier,
                    "role" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newRole == "admin") {
                batch.set(
                    db.collection("admins").document(targetUid),
                    mapOf(
                        "uid" to targetUid,
                        "email" to targetEmail.trim().ifBlank { "admin@grampulse.app" }.take(150),
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val logId = "alog_${UUID.randomUUID().toString().take(12)}"
            batch.set(
                db.collection("admin_logs").document(logId),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(150),
                    "eventType" to "USER_ACTION",
                    "targetUserId" to targetUid,
                    "summary" to "Updated user ($newStatus / $newTier / $newRole)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateGlobalSettings(
        maintenanceMode: Boolean,
        demoModeAllowed: Boolean,
        aiDailyQuotaLimit: Long,
        announcementBanner: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val adminEmail = auth.currentUser?.email ?: "admin@grampulse.app"
        val path = "app_settings/global"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("app_settings").document("global"),
                mapOf(
                    "maintenanceMode" to maintenanceMode,
                    "demoModeAllowed" to demoModeAllowed,
                    "aiDailyQuotaLimit" to aiDailyQuotaLimit.coerceIn(1L, 100000L),
                    "announcementBanner" to announcementBanner.trim().take(300),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logId = "alog_${UUID.randomUUID().toString().take(12)}"
            batch.set(
                db.collection("admin_logs").document(logId),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(150),
                    "eventType" to "SETTINGS_CHANGE",
                    "targetUserId" to "",
                    "summary" to "Saved global settings (quota=$aiDailyQuotaLimit, maintenance=$maintenanceMode)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
