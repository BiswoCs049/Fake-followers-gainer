package com.example

import com.example.core.GrowthAnalyticsCalculator
import com.example.model.FollowerSnapshot
import com.example.model.PostAnalytics
import com.example.ui.components.formatCompactCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM Unit & White-Box Tests covering internal branches, boundary conditions,
 * arithmetic invariants, and division-by-zero guards in GrowthAnalyticsCalculator.
 */
class GrowthAnalyticsWhiteBoxTest {

    @Test
    fun `whitebox empty snapshot list returns zeroed non-increasing summary`() {
        val summary = GrowthAnalyticsCalculator.computeGrowthSummary(emptyList())
        assertEquals(0L, summary.currentFollowers)
        assertEquals(0L, summary.dailyGain)
        assertEquals(0L, summary.weeklyGain)
        assertEquals(0L, summary.periodNetGain)
        assertEquals(0.0, summary.avgDailyGain, 0.0001)
        assertEquals(0.0, summary.growthRatePercent, 0.0001)
        assertEquals(0L, summary.projected30DayFollowers)
        assertFalse(summary.isIncreasing)
    }

    @Test
    fun `whitebox unsorted dateLabels are sorted before computing daily and weekly gains`() {
        val snapshots = listOf(
            FollowerSnapshot(dateLabel = "2026-12-03", followers = 1200L, netGain = 60L),
            FollowerSnapshot(dateLabel = "2026-12-01", followers = 1090L, netGain = 40L),
            FollowerSnapshot(dateLabel = "2026-12-02", followers = 1140L, netGain = 50L)
        )
        val summary = GrowthAnalyticsCalculator.computeGrowthSummary(snapshots)
        assertEquals(1200L, summary.currentFollowers)
        assertEquals(60L, summary.dailyGain)
        assertEquals(150L, summary.weeklyGain)
        assertEquals(150L, summary.periodNetGain)
        // Baseline = 1090 - 40 = 1050; growth = 150 / 1050 * 100 = 14.2857%
        assertEquals(14.2857, summary.growthRatePercent, 0.01)
        assertTrue(summary.isIncreasing)
    }

    @Test
    fun `whitebox zero starting baseline guards against division by zero`() {
        val snapshots = listOf(
            FollowerSnapshot(dateLabel = "2026-12-01", followers = 0L, netGain = 0L)
        )
        val summary = GrowthAnalyticsCalculator.computeGrowthSummary(snapshots)
        assertEquals(0.0, summary.growthRatePercent, 0.0001)
        assertFalse(summary.isIncreasing)
    }

    @Test
    fun `whitebox negative net follower loss does not project negative gains`() {
        val snapshots = listOf(
            FollowerSnapshot(dateLabel = "2026-12-01", followers = 5000L, netGain = -20L),
            FollowerSnapshot(dateLabel = "2026-12-02", followers = 4970L, netGain = -30L)
        )
        val summary = GrowthAnalyticsCalculator.computeGrowthSummary(snapshots)
        assertEquals(-50L, summary.weeklyGain)
        assertFalse(summary.isIncreasing)
        // Projection should hold steady at current followers rather than add negative delta
        assertEquals(4970L, summary.projected30DayFollowers)
    }

    @Test
    fun `whitebox post engagement rate guards zero reach and clamps to 0-100`() {
        assertEquals(0.0, GrowthAnalyticsCalculator.computePostEngagementRate(100, 10, 5, 2, 0L), 0.0001)
        assertEquals(0.0, GrowthAnalyticsCalculator.computePostEngagementRate(-50, 0, 0, 0, 500L), 0.0001)
        assertEquals(100.0, GrowthAnalyticsCalculator.computePostEngagementRate(900, 200, 100, 50, 1000L), 0.0001)
        // (100+20+15+5)/2000 * 100 = 7.0%
        assertEquals(7.0, GrowthAnalyticsCalculator.computePostEngagementRate(100, 20, 15, 5, 2000L), 0.0001)
    }

    @Test
    fun `whitebox account engagement rate falls back cleanly when media or followers are zero`() {
        assertEquals(3.2, GrowthAnalyticsCalculator.computeAccountEngagementRate(500L, 0, 10000L), 0.0001)
        assertEquals(3.2, GrowthAnalyticsCalculator.computeAccountEngagementRate(500L, 5, 0L), 0.0001)
        // avg 250 interactions per post / 5000 followers = 5.0%
        assertEquals(5.0, GrowthAnalyticsCalculator.computeAccountEngagementRate(1000L, 4, 5000L), 0.0001)
    }

    @Test
    fun `whitebox OAuth multi-day sync computes positive zero and negative netGain`() {
        assertEquals(0L, GrowthAnalyticsCalculator.computeOAuthNetGain(null, 1500L))
        assertEquals(0L, GrowthAnalyticsCalculator.computeOAuthNetGain(-1L, 1500L))
        assertEquals(85L, GrowthAnalyticsCalculator.computeOAuthNetGain(1500L, 1585L))
        assertEquals(-12L, GrowthAnalyticsCalculator.computeOAuthNetGain(1500L, 1488L))
    }

    @Test
    fun `whitebox formatCompactCount boundary checks`() {
        assertEquals("0", formatCompactCount(0L))
        assertEquals("999", formatCompactCount(999L))
        assertEquals("1.0K", formatCompactCount(1000L))
        assertEquals("12.5K", formatCompactCount(12480L))
        assertEquals("1.5M", formatCompactCount(1_500_000L))
    }

    @Test
    fun `whitebox demo seed data internal sum matches finalFollowers invariant`() {
        val seed = GrowthAnalyticsCalculator.demoSeedData()
        assertEquals(14, seed.dailyGains.size)
        assertEquals(11040L, seed.initialFollowers)
        assertEquals(12480L, seed.finalFollowers)
        assertEquals(seed.initialFollowers + seed.dailyGains.sum(), seed.finalFollowers)
    }
}
