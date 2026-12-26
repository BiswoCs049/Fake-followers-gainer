package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val niche: String = "",
    val role: String = "creator",
    val status: String = "active",
    val subscriptionTier: String = "free",
    val aiCallsCount: Long = 0L,
    val connectedAccountsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdminRole: Boolean
        get() = role == "admin" || email.equals("biswoprakash337@gmail.com", ignoreCase = true)

    val isSuspended: Boolean
        get() = status == "suspended"
}

@Keep
@IgnoreExtraProperties
data class InstagramAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val igUserId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val niche: String = "",
    val profilePictureUrl: String = "",
    val connectionMode: String = "DEMO", // OAUTH | DEMO
    val connectionStatus: String = "CONNECTED", // CONNECTED | DISCONNECTED | TOKEN_EXPIRING
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val mediaCount: Long = 0L,
    val reach30d: Long = 0L,
    val impressions30d: Long = 0L,
    val profileVisits30d: Long = 0L,
    val engagementRate: Double = 0.0,
    val tokenExpiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowerSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val dateLabel: String = "",
    val followers: Long = 0L,
    val netGain: Long = 0L,
    val reach: Long = 0L,
    val impressions: Long = 0L,
    val engagementRate: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostAnalytics(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val captionSnippet: String = "",
    val mediaType: String = "REEL", // REEL | CAROUSEL | IMAGE
    val likes: Long = 0L,
    val comments: Long = 0L,
    val saves: Long = 0L,
    val shares: Long = 0L,
    val reach: Long = 0L,
    val engagementRate: Double = 0.0,
    val postedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HashtagCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val niche: String = "",
    val popularTags: List<String> = emptyList(),
    val mediumTags: List<String> = emptyList(),
    val nicheTags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedCaption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postType: String = "Reel",
    val toneStyle: String = "Inspiring",
    val topic: String = "",
    val captionText: String = "",
    val callToAction: String = "",
    val hashtags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentCalendarItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val title: String = "",
    val contentType: String = "REEL", // REEL | CAROUSEL | POST | STORY
    val scheduledDate: String = "",
    val scheduledTime: String = "18:00",
    val draftCaption: String = "",
    val hashtagsText: String = "",
    val status: String = "IDEA", // IDEA | DRAFT | SCHEDULED | PUBLISHED
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitorAnalysis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val publicFollowers: Long = 0L,
    val postsPerWeek: Double = 0.0,
    val categories: List<String> = emptyList(),
    val engagementObservation: String = "",
    val strategySuggestion: String = "",
    val dataSource: String = "PUBLIC_ESTIMATE_MANUAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "GROWTH_TIP", // REMINDER | GROWTH_TIP | SYSTEM
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val demoModeAllowed: Boolean = true,
    val aiDailyQuotaLimit: Long = 100L,
    val announcementBanner: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val eventType: String = "USER_ACTION",
    val targetUserId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun serverTimestamp(): FieldValue = FieldValue.serverTimestamp()
