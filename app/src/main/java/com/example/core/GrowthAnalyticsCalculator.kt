package com.example.core

import com.example.model.FollowerSnapshot
import com.example.model.PostAnalytics
import java.util.Locale

data class FollowerGrowthSummary(
    val currentFollowers: Long,
    val dailyGain: Long,
    val weeklyGain: Long,
    val periodNetGain: Long,
    val avgDailyGain: Double,
    val growthRatePercent: Double,
    val projected30DayFollowers: Long,
    val isIncreasing: Boolean
)

data class FormatEngagementBreakdown(
    val reelAverageEr: Double,
    val carouselAverageEr: Double,
    val imageAverageEr: Double,
    val bestFormat: String,
    val bestFormatEr: Double
)

data class DemoSeedData(
    val initialFollowers: Long,
    val dailyGains: List<Long>,
    val finalFollowers: Long,
    val baselineEngagementRate: Double
)

object GrowthAnalyticsCalculator {

    fun demoSeedData(): DemoSeedData {
        val gains = listOf(42L, 58L, 35L, 84L, 112L, 67L, 95L, 128L, 74L, 146L, 118L, 162L, 134L, 185L)
        val initial = 11040L
        return DemoSeedData(
            initialFollowers = initial,
            dailyGains = gains,
            finalFollowers = initial + gains.sum(),
            baselineEngagementRate = 5.42
        )
    }

    fun computeGrowthSummary(snapshots: List<FollowerSnapshot>): FollowerGrowthSummary {
        if (snapshots.isEmpty()) {
            return FollowerGrowthSummary(
                currentFollowers = 0L,
                dailyGain = 0L,
                weeklyGain = 0L,
                periodNetGain = 0L,
                avgDailyGain = 0.0,
                growthRatePercent = 0.0,
                projected30DayFollowers = 0L,
                isIncreasing = false
            )
        }

        val ordered = snapshots.sortedBy { it.dateLabel }
        val latest = ordered.last()
        val first = ordered.first()
        val periodSnapshots = ordered.takeLast(30)
        val weeklySnapshots = ordered.takeLast(7)

        val dailyGain = latest.netGain
        val weeklyGain = weeklySnapshots.sumOf { it.netGain }
        val periodNetGain = periodSnapshots.sumOf { it.netGain }
        val avgDailyGain = periodNetGain.toDouble() / periodSnapshots.size.coerceAtLeast(1)

        val startingBaseline = (first.followers - first.netGain).takeIf { it > 0L } ?: first.followers
        val growthRatePercent = if (startingBaseline > 0L) {
            ((latest.followers - startingBaseline).toDouble() / startingBaseline.toDouble()) * 100.0
        } else {
            0.0
        }

        val projectedDelta = if (avgDailyGain > 0.0) (avgDailyGain * 30.0).toLong() else 0L
        val projected30Day = (latest.followers + projectedDelta).coerceAtLeast(0L)

        return FollowerGrowthSummary(
            currentFollowers = latest.followers,
            dailyGain = dailyGain,
            weeklyGain = weeklyGain,
            periodNetGain = periodNetGain,
            avgDailyGain = avgDailyGain,
            growthRatePercent = growthRatePercent,
            projected30DayFollowers = projected30Day,
            isIncreasing = periodNetGain > 0L || weeklyGain > 0L
        )
    }

    fun computeOAuthNetGain(previousFollowers: Long?, currentFollowers: Long): Long {
        if (previousFollowers == null || previousFollowers < 0L) return 0L
        return currentFollowers - previousFollowers
    }

    fun computePostEngagementRate(
        likes: Long,
        comments: Long,
        saves: Long,
        shares: Long,
        reach: Long
    ): Double {
        if (reach <= 0L) return 0.0
        val totalInteractions = (likes.coerceAtLeast(0L) +
            comments.coerceAtLeast(0L) +
            saves.coerceAtLeast(0L) +
            shares.coerceAtLeast(0L)).toDouble()
        return ((totalInteractions / reach.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun computeAccountEngagementRate(
        totalInteractionsAcrossMedia: Long,
        mediaCount: Int,
        followersCount: Long
    ): Double {
        if (mediaCount <= 0 || followersCount <= 0L) return 3.2
        val avgInteractionsPerPost = totalInteractionsAcrossMedia.coerceAtLeast(0L).toDouble() / mediaCount.toDouble()
        return ((avgInteractionsPerPost / followersCount.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun computeFormatAverages(posts: List<PostAnalytics>): FormatEngagementBreakdown {
        val reelAvg = posts.filter { it.mediaType.equals("REEL", ignoreCase = true) }
            .map { it.engagementRate }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0
        val carouselAvg = posts.filter { it.mediaType.equals("CAROUSEL", ignoreCase = true) }
            .map { it.engagementRate }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0
        val imageAvg = posts.filter {
            it.mediaType.equals("IMAGE", ignoreCase = true) || it.mediaType.equals("POST", ignoreCase = true)
        }
            .map { it.engagementRate }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0

        val candidates = listOf(
            "REEL" to reelAvg,
            "CAROUSEL" to carouselAvg,
            "IMAGE" to imageAvg
        )
        val best = candidates.maxByOrNull { it.second } ?: ("REEL" to 0.0)

        return FormatEngagementBreakdown(
            reelAverageEr = reelAvg,
            carouselAverageEr = carouselAvg,
            imageAverageEr = imageAvg,
            bestFormat = best.first,
            bestFormatEr = best.second
        )
    }

    fun formatSignedDelta(value: Long): String = when {
        value > 0L -> "+$value"
        else -> value.toString()
    }

    fun formatGrowthPercent(percent: Double): String =
        String.format(Locale.US, "%+.1f%%", percent)
}
