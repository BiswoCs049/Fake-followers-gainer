package com.example.model

data class HashtagGenerationResult(
    val topic: String,
    val niche: String,
    val popularTags: List<String>,
    val mediumTags: List<String>,
    val nicheTags: List<String>,
    val strategyTip: String
)

data class CaptionVariant(
    val styleLabel: String,
    val captionBody: String,
    val emojis: List<String>,
    val callToAction: String,
    val hashtags: List<String>
)

data class CaptionGenerationResult(
    val postType: String,
    val topic: String,
    val variants: List<CaptionVariant>
)

data class GrowthAuditResult(
    val trendSummary: String,
    val topContentDrivers: List<String>,
    val organicStrategies: List<String>,
    val bestPostingTimes: List<String>,
    val dailyActionItem: String
)

data class ProfileOptimizationResult(
    val overallScore: Int,
    val usernameFeedback: String,
    val bioAnalysis: String,
    val suggestedBioRewrite: String,
    val ctaSuggestion: String,
    val consistencyTips: List<String>
)

data class CompetitorInsightResult(
    val handle: String,
    val categories: List<String>,
    val engagementObservation: String,
    val strategySuggestion: String,
    val contentIdeas: List<String>
)

data class ContentIdeaSuggestion(
    val title: String,
    val contentType: String,
    val hook: String,
    val bestTime: String
)
