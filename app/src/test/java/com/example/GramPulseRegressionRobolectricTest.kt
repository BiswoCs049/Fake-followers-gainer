package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.core.GrowthAnalyticsCalculator
import com.example.model.FollowerSnapshot
import com.example.network.MetaOAuthHelper
import com.example.ui.components.FollowerGrowthLineChart
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.ReachPerformanceBarChart
import com.example.ui.screens.ConnectInstagramDialog
import com.example.ui.theme.GramPulseTheme
import com.example.ui.theme.ThemeMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression & Robolectric Compose UI Tests guarding against:
 * 1) Meta OAuth redirect URI / placeholder config regressions
 * 2) Broken Demo Mode vs Meta OAuth tab gating in ConnectInstagramDialog
 * 3) Empty-state and populated-state rendering regressions on FollowerGrowthLineChart & KPI cards
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GramPulseRegressionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `regression MetaOAuthHelper uses configured redirect URI and blocks unconfigured placeholder`() {
        assertFalse(
            "Placeholder YOUR_META_APP_ID must not be treated as configured OAuth App ID",
            MetaOAuthHelper.isMetaAppConfigured
        )
        val url = MetaOAuthHelper.buildAuthorizationUrl(state = "user_123")
        assertTrue(url.startsWith("https://www.facebook.com/v21.0/dialog/oauth"))
        assertTrue(url.contains("redirect_uri=grampulse%3A%2F%2Foauth%2Fmeta"))
        assertTrue(url.contains("response_type=token"))
        assertTrue(url.contains("state=user_123"))
        assertTrue(url.contains("instagram_manage_insights"))
    }

    @Test
    fun `regression ConnectInstagramDialog enables Demo Mode and disables empty OAuth submit`() {
        var connectedDemoHandle: String? = null
        var connectedOfficialId: String? = null

        composeRule.setContent {
            GramPulseTheme(themeMode = ThemeMode.LIGHT) {
                ConnectInstagramDialog(
                    demoAllowed = true,
                    onDismiss = {},
                    onConnectDemo = { handle, _, _ -> connectedDemoHandle = handle },
                    onConnectOfficial = { id, _, _ -> connectedOfficialId = id },
                    onLaunchOAuthBrowser = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Demo Mode tab is active by default and submit button is enabled
        composeRule.onNodeWithText("Create Demo Account").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("Create Demo Account").performClick()
        composeRule.waitForIdle()
        assertEquals("atelier_roam", connectedDemoHandle)

        // Switch to Meta OAuth API tab: submit must remain disabled until ID & token are provided
        composeRule.onNodeWithText("Meta OAuth API").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Connect & Sync").assertIsDisplayed().assertIsNotEnabled()

        composeRule.onNodeWithText("Instagram Business Account ID").performTextInput("17841400123")
        composeRule.onNodeWithText("Graph API OAuth Access Token").performTextInput("EAAB_test_token")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connect & Sync").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals("17841400123", connectedOfficialId)
    }

    @Test
    fun `regression FollowerGrowthLineChart handles empty and populated follower curves without crash`() {
        val seed = GrowthAnalyticsCalculator.demoSeedData()
        var running = seed.initialFollowers
        val populated = seed.dailyGains.mapIndexed { idx, gain ->
            running += gain
            FollowerSnapshot(
                dateLabel = "2026-12-${(idx + 1).toString().padStart(2, '0')}",
                followers = running,
                netGain = gain,
                reach = 5000L + idx * 400L
            )
        }

        composeRule.setContent {
            GramPulseTheme(themeMode = ThemeMode.LIGHT) {
                MetricKpiCard(
                    label = "Followers",
                    value = "12.5K",
                    deltaLabel = "+947 this week",
                    icon = Icons.Rounded.Groups,
                    accentColor = Color(0xFFE1306C)
                )
                FollowerGrowthLineChart(snapshots = populated)
                ReachPerformanceBarChart(snapshots = populated)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Followers").assertIsDisplayed()
        composeRule.onNodeWithText("12.5K").assertIsDisplayed()
        composeRule.onNodeWithText("+947 this week").assertIsDisplayed()
        composeRule.onNodeWithText("12480 followers").assertIsDisplayed()
    }

    @Test
    fun `regression FollowerGrowthLineChart empty state renders clear prompt`() {
        composeRule.setContent {
            GramPulseTheme(themeMode = ThemeMode.DARK) {
                FollowerGrowthLineChart(snapshots = emptyList())
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Connect an account to view growth trend.").assertIsDisplayed()
    }
}
