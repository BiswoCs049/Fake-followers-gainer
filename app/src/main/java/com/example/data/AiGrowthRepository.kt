package com.example.data

import android.util.Log
import com.example.model.CaptionGenerationResult
import com.example.model.CaptionVariant
import com.example.model.CompetitorInsightResult
import com.example.model.ContentIdeaSuggestion
import com.example.model.FollowerSnapshot
import com.example.model.GrowthAuditResult
import com.example.model.HashtagGenerationResult
import com.example.model.InstagramAccount
import com.example.model.PostAnalytics
import com.example.model.ProfileOptimizationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiGrowthRepository {

    private val systemPrompt = content {
        text(
            "You are GramPulse AI, an ethical organic Instagram growth strategist. " +
                "You ONLY recommend authentic audience-building, content quality, storytelling, and community engagement strategies. " +
                "Never suggest bots, fake followers, engagement pods, scraping, or spam."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamStructuredJson(
        schema: Schema,
        promptText: String,
        maxTokens: Int = 4096
    ): String {
        fun buildModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonText.isNotBlank()) { "AI returned an empty response." }
        return jsonText
    }

    // 1. AI Hashtag Generator
    private val hashtagSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "popularTags" to Schema.array(Schema.string(), "6-8 high-volume discovery hashtags starting with #"),
                "mediumTags" to Schema.array(Schema.string(), "6-8 mid-competition hashtags starting with #"),
                "nicheTags" to Schema.array(Schema.string(), "6-8 laser-focused niche hashtags starting with #"),
                "strategyTip" to Schema.string("One concise tip on combining these hashtag tiers organically")
            )
        )
    }

    suspend fun generateHashtags(topic: String, niche: String): Result<HashtagGenerationResult> = try {
        val raw = streamStructuredJson(
            schema = hashtagSchema,
            promptText = "Generate authentic, relevant Instagram hashtags for post topic '$topic' in niche '$niche'. " +
                "Avoid banned, spammy, or irrelevant hashtags. Format every tag starting with #."
        )
        val json = JSONObject(raw)
        val popular = json.getJSONArray("popularTags").toStringList()
        val medium = json.getJSONArray("mediumTags").toStringList()
        val nicheList = json.getJSONArray("nicheTags").toStringList()
        val tip = json.optString("strategyTip", "Mix 3 niche, 4 medium, and 3 popular tags for balanced reach.")
        Result.success(
            HashtagGenerationResult(
                topic = topic,
                niche = niche,
                popularTags = popular,
                mediumTags = medium,
                nicheTags = nicheList,
                strategyTip = tip
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Hashtag generation failed", e)
        Result.failure(e)
    }

    // 2. AI Caption Generator
    private val captionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "variants" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "styleLabel" to Schema.string("Style name e.g. Storytelling, Punchy Hook, Educational"),
                            "captionBody" to Schema.string("Full engaging Instagram caption with natural line breaks"),
                            "emojis" to Schema.array(Schema.string(), "3-5 fitting emojis"),
                            "callToAction" to Schema.string("Genuine conversation-starting CTA"),
                            "hashtags" to Schema.array(Schema.string(), "5-8 relevant hashtags starting with #")
                        )
                    ),
                    description = "3 distinct caption variants"
                )
            )
        )
    }

    suspend fun generateCaptions(
        postType: String,
        topic: String,
        tone: String,
        audienceNiche: String
    ): Result<CaptionGenerationResult> = try {
        val raw = streamStructuredJson(
            schema = captionSchema,
            promptText = "Write 3 distinct Instagram caption variants for a $postType post about '$topic'. " +
                "Target tone: $tone. Creator niche: $audienceNiche. " +
                "Include strong opening hooks, natural emojis, meaningful save/comment CTAs, and relevant hashtags.",
            maxTokens = 6144
        )
        val json = JSONObject(raw)
        val array = json.getJSONArray("variants")
        val variants = (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            CaptionVariant(
                styleLabel = obj.optString("styleLabel", "Variant ${idx + 1}"),
                captionBody = obj.getString("captionBody"),
                emojis = obj.getJSONArray("emojis").toStringList(),
                callToAction = obj.optString("callToAction", "What do you think? Share below!"),
                hashtags = obj.getJSONArray("hashtags").toStringList()
            )
        }
        Result.success(CaptionGenerationResult(postType = postType, topic = topic, variants = variants))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Caption generation failed", e)
        Result.failure(e)
    }

    // 3. Followers Growth & Engagement Audit
    private val growthAuditSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "trendSummary" to Schema.string("Concise analysis of current follower momentum and engagement rate"),
                "topContentDrivers" to Schema.array(Schema.string(), "3 patterns from top-performing content"),
                "organicStrategies" to Schema.array(Schema.string(), "4 actionable ethical strategies to attract genuine followers"),
                "bestPostingTimes" to Schema.array(Schema.string(), "3 optimal posting windows based on creator niche & metrics"),
                "dailyActionItem" to Schema.string("Single highest-impact action to do today")
            )
        )
    }

    suspend fun analyzeGrowthAndEngagement(
        account: InstagramAccount,
        snapshots: List<FollowerSnapshot>,
        posts: List<PostAnalytics>
    ): Result<GrowthAuditResult> = try {
        val recentTrend = snapshots.takeLast(7).joinToString("; ") {
            "${it.dateLabel}: ${it.followers} (+${it.netGain}, reach ${it.reach})"
        }
        val topPostsSummary = posts.sortedByDescending { it.engagementRate }.take(5).joinToString("; ") {
            "[${it.mediaType}] '${it.captionSnippet.take(50)}' (${it.likes} likes, ${it.comments} comments, ${it.saves} saves, ER ${String.format("%.1f", it.engagementRate)}%)"
        }
        val raw = streamStructuredJson(
            schema = growthAuditSchema,
            promptText = "Analyze this Instagram creator account (@${account.username}, niche '${account.niche}'): " +
                "Followers=${account.followersCount}, 30d Reach=${account.reach30d}, EngagementRate=${account.engagementRate}%. " +
                "Recent 7-day snapshots: [$recentTrend]. Top posts: [$topPostsSummary]. " +
                "Provide concrete, organic growth recommendations, content drivers, and best times to post."
        )
        val json = JSONObject(raw)
        Result.success(
            GrowthAuditResult(
                trendSummary = json.getString("trendSummary"),
                topContentDrivers = json.getJSONArray("topContentDrivers").toStringList(),
                organicStrategies = json.getJSONArray("organicStrategies").toStringList(),
                bestPostingTimes = json.getJSONArray("bestPostingTimes").toStringList(),
                dailyActionItem = json.getString("dailyActionItem")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Growth audit failed", e)
        Result.failure(e)
    }

    // 4. Profile Optimization Analyzer
    private val profileOptSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "overallScore" to Schema.integer("Profile readiness score from 0 to 100"),
                "usernameFeedback" to Schema.string("Review of handle memorability and searchability"),
                "bioAnalysis" to Schema.string("Evaluation of clarity, value proposition, and niche signals"),
                "suggestedBioRewrite" to Schema.string("Ready-to-paste optimized Instagram bio under 150 characters"),
                "ctaSuggestion" to Schema.string("Strong call-to-action line for bio link"),
                "consistencyTips" to Schema.array(Schema.string(), "3 visual & posting consistency improvements")
            )
        )
    }

    suspend fun optimizeProfile(
        username: String,
        bio: String,
        niche: String,
        hasProfilePhoto: Boolean
    ): Result<ProfileOptimizationResult> = try {
        val raw = streamStructuredJson(
            schema = profileOptSchema,
            promptText = "Audit this Instagram profile for organic follower conversion: " +
                "Handle='@$username', Bio='$bio', Niche='$niche', HasProfilePicture=$hasProfilePhoto. " +
                "Score it 0-100 and craft an improved, concise bio under 150 chars."
        )
        val json = JSONObject(raw)
        Result.success(
            ProfileOptimizationResult(
                overallScore = json.optInt("overallScore", 75).coerceIn(0, 100),
                usernameFeedback = json.getString("usernameFeedback"),
                bioAnalysis = json.getString("bioAnalysis"),
                suggestedBioRewrite = json.getString("suggestedBioRewrite"),
                ctaSuggestion = json.getString("ctaSuggestion"),
                consistencyTips = json.getJSONArray("consistencyTips").toStringList()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Profile optimization failed", e)
        Result.failure(e)
    }

    // 5. Public Competitor Strategy Insights
    private val competitorSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "categories" to Schema.array(Schema.string(), "3-5 content pillars observed"),
                "engagementObservation" to Schema.string("Objective analysis of their public cadence and audience interaction"),
                "strategySuggestion" to Schema.string("How the user can differentiate ethically without copying"),
                "contentIdeas" to Schema.array(Schema.string(), "3 differentiated post ideas inspired by market gaps")
            )
        )
    }

    suspend fun analyzePublicCompetitor(
        handle: String,
        publicFollowers: Long,
        postsPerWeek: Double,
        publicBio: String,
        userNiche: String
    ): Result<CompetitorInsightResult> = try {
        val raw = streamStructuredJson(
            schema = competitorSchema,
            promptText = "Provide ethical competitive benchmarking for public Instagram profile '@$handle' " +
                "(Public followers: $publicFollowers, Posting frequency: $postsPerWeek/week, Public bio: '$publicBio'). " +
                "My account niche is '$userNiche'. Identify content categories, engagement observations, and differentiation strategy."
        )
        val json = JSONObject(raw)
        Result.success(
            CompetitorInsightResult(
                handle = handle,
                categories = json.getJSONArray("categories").toStringList(),
                engagementObservation = json.getString("engagementObservation"),
                strategySuggestion = json.getString("strategySuggestion"),
                contentIdeas = json.getJSONArray("contentIdeas").toStringList()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Competitor analysis failed", e)
        Result.failure(e)
    }

    // 6. Content Planner AI Idea Generator
    private val plannerIdeasSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Short post concept title"),
                            "contentType" to Schema.enumeration(listOf("REEL", "CAROUSEL", "POST", "STORY"), "Format"),
                            "hook" to Schema.string("Opening 2-second hook or first slide headline"),
                            "bestTime" to Schema.string("Recommended time in HH:mm 24h format e.g. 18:30")
                        )
                    ),
                    description = "4 content ideas for the upcoming week"
                )
            )
        )
    }

    suspend fun generatePlannerIdeas(niche: String): Result<List<ContentIdeaSuggestion>> = try {
        val raw = streamStructuredJson(
            schema = plannerIdeasSchema,
            promptText = "Suggest 4 diverse high-retention Instagram content ideas (Reels, Carousels, Stories) for niche '$niche'."
        )
        val array = JSONObject(raw).getJSONArray("ideas")
        val ideas = (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            ContentIdeaSuggestion(
                title = obj.getString("title"),
                contentType = obj.optString("contentType", "REEL"),
                hook = obj.optString("hook", ""),
                bestTime = obj.optString("bestTime", "18:00")
            )
        }
        Result.success(ideas)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Planner idea generation failed", e)
        Result.failure(e)
    }

    private fun org.json.JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }

    private companion object {
        const val TAG = "AiGrowthRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
