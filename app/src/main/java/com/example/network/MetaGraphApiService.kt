package com.example.network

import android.net.Uri
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class IgProfileResponse(
    val id: String = "",
    val username: String = "",
    val name: String? = null,
    val biography: String? = null,
    @Json(name = "followers_count") val followersCount: Long = 0L,
    @Json(name = "follows_count") val followsCount: Long = 0L,
    @Json(name = "media_count") val mediaCount: Long = 0L,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class IgMediaListResponse(
    val data: List<IgMediaItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgMediaItem(
    val id: String = "",
    val caption: String? = null,
    @Json(name = "media_type") val mediaType: String = "IMAGE",
    @Json(name = "like_count") val likeCount: Long = 0L,
    @Json(name = "comments_count") val commentsCount: Long = 0L,
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class IgInsightsResponse(
    val data: List<IgInsightMetric> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgInsightMetric(
    val name: String = "",
    val values: List<IgInsightValue> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgInsightValue(
    val value: Long = 0L
)

@JsonClass(generateAdapter = true)
data class IgBusinessDiscoveryWrapper(
    @Json(name = "business_discovery") val businessDiscovery: IgBusinessDiscoveryProfile? = null
)

@JsonClass(generateAdapter = true)
data class IgBusinessDiscoveryProfile(
    val username: String = "",
    val biography: String? = null,
    @Json(name = "followers_count") val followersCount: Long = 0L,
    @Json(name = "media_count") val mediaCount: Long = 0L,
    val media: IgMediaListResponse? = null
)

interface MetaGraphApiService {

    @GET("{igUserId}")
    suspend fun getAccountProfile(
        @Path("igUserId") igUserId: String,
        @Query("fields") fields: String = "id,username,name,biography,followers_count,follows_count,media_count,profile_picture_url",
        @Query("access_token") accessToken: String
    ): IgProfileResponse

    @GET("{igUserId}/media")
    suspend fun getRecentMedia(
        @Path("igUserId") igUserId: String,
        @Query("fields") fields: String = "id,caption,media_type,like_count,comments_count,timestamp",
        @Query("limit") limit: Int = 10,
        @Query("access_token") accessToken: String
    ): IgMediaListResponse

    @GET("{igUserId}/insights")
    suspend fun getAccountInsights(
        @Path("igUserId") igUserId: String,
        @Query("metric") metric: String = "reach,impressions,profile_views",
        @Query("period") period: String = "days_28",
        @Query("access_token") accessToken: String
    ): IgInsightsResponse

    @GET("{igUserId}")
    suspend fun discoverPublicBusinessAccount(
        @Path("igUserId") igUserId: String,
        @Query("fields") fields: String,
        @Query("access_token") accessToken: String
    ): IgBusinessDiscoveryWrapper

    companion object {
        private const val BASE_URL = "https://graph.facebook.com/v21.0/"

        fun create(): MetaGraphApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(MetaGraphApiService::class.java)
        }
    }
}

object MetaOAuthHelper {
    val isMetaAppConfigured: Boolean
        get() = BuildConfig.META_APP_ID.isNotBlank() && BuildConfig.META_APP_ID != "YOUR_META_APP_ID"

    fun buildAuthorizationUrl(state: String): String {
        val appId = BuildConfig.META_APP_ID
        val redirectUri = BuildConfig.META_REDIRECT_URI.ifBlank { "grampulse://oauth/meta" }
        return Uri.Builder()
            .scheme("https")
            .authority("www.facebook.com")
            .appendPath("v21.0")
            .appendPath("dialog")
            .appendPath("oauth")
            .appendQueryParameter("client_id", appId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", "instagram_basic,instagram_manage_insights,pages_show_list")
            .appendQueryParameter("response_type", "token")
            .appendQueryParameter("state", state)
            .build()
            .toString()
    }
}
