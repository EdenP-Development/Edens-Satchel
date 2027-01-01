package com.playereden.edensatchel

import android.animation.ValueAnimator
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import androidx.core.view.WindowCompat

// Dedicated emulator lane only. Observe Compose semantics rather than external XML.
class StartupBrandingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var original: String? = null
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .bufferedReader().use { it.readText().trim() }

    @Before fun rememberScale() {
        original = shell("settings get global animator_duration_scale")
    }
    @After fun restoreScale() {
        try { scenario?.close() } finally {
            compose.mainClock.autoAdvance = true
            original?.let {
                if (it == "null") shell("settings delete global animator_duration_scale")
                else shell("settings put global animator_duration_scale $it")
            }
        }
    }
    private fun launch(scale: Int) {
        shell("settings put global animator_duration_scale $scale")
        compose.waitUntil(10000) { ValueAnimator.areAnimatorsEnabled() == (scale != 0) }
        compose.mainClock.autoAdvance = false
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.mainClock.advanceTimeBy(100)
    }
    private fun assertSystemBarAppearance(lightSurface: Boolean) {
        requireNotNull(scenario).onActivity { activity ->
            val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            assertEquals("Status bar icon appearance", lightSurface, bars.isAppearanceLightStatusBars)
            assertEquals("Navigation bar icon appearance", lightSurface, bars.isAppearanceLightNavigationBars)
        }
    }
    private fun visibleBrand() {
        compose.onNodeWithTag("startup_branding").assertExists()
        compose.onNodeWithContentDescription("Spudacus", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Dice tray").assertDoesNotExist()
        assertSystemBarAppearance(lightSurface = true)
    }
    private fun menu() {
        compose.mainClock.autoAdvance = true
        compose.waitUntil(15000) {
            runCatching { compose.onNodeWithText("Dice tray").assertExists(); true }.getOrDefault(false)
        }
        compose.onNodeWithTag("startup_branding").assertDoesNotExist()
        assertSystemBarAppearance(lightSurface = false)
    }
    @Test fun tapSkipsAndMenuIsIsolated() {
        launch(1)
        visibleBrand()
        compose.onNodeWithTag("startup_branding").performClick()
        menu()
    }
    @Test fun backSkipsInsteadOfClosingActivity() {
        launch(1)
        visibleBrand()
        requireNotNull(scenario).onActivity { it.onBackPressedDispatcher.onBackPressed() }
        menu()
    }
    @Test fun normalStartupCompletes() {
        launch(1)
        visibleBrand()
        menu()
    }
    @Test fun recreationDoesNotReplay() {
        launch(1)
        visibleBrand()
        compose.mainClock.autoAdvance = true
        requireNotNull(scenario).recreate()
        menu()
    }
    @Test fun reducedMotionBypassesBranding() {
        launch(0)
        compose.onNodeWithTag("startup_branding").assertDoesNotExist()
        menu()
    }
}
