package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class DiceTrayTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun open() {
        compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("open-dice").assertExists(); true }.getOrDefault(false) }
        compose.onNodeWithTag("open-dice").performScrollTo().performClick()
    }
    private fun clickTag(tag: String) {
        compose.waitUntil(10000) { runCatching { compose.onNodeWithTag(tag).assertIsEnabled(); true }.getOrDefault(false) }
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }
    private fun text(tag:String):String =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("") { it.text }
    @Test fun defaultD20AndReturn() {
        open()
        clickTag("roll-dice")
        val result = text("dice-total").substringAfter("Total: ").toInt()
        assertTrue(result in 1..20)
        compose.onNodeWithText("Back to Satchel").performScrollTo().performClick()
        compose.onNodeWithTag("open-dice").assertIsDisplayed()
    }
    @Test fun percentileWithQuantityAndModifier() {
        open()
        clickTag("die-100")
        compose.onNodeWithContentDescription("Increase Quantity").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Decrease Modifier").performScrollTo().performClick()
        clickTag("roll-dice")
        val faces=text("dice-faces").substringAfter("Faces: ").split(", ").map { it.toInt() }
        assertEquals(2,faces.size)
        assertTrue(faces.all { it in 1..100 })
        assertEquals(faces.sum()-1,text("dice-total").substringAfter("Total: ").toInt())
    }
    @Test fun reducedMotionRollIsImmediate() {
        compose.waitUntil(10000) { runCatching { compose.onNodeWithText("Preferences ready.").assertExists(); true }.getOrDefault(false) }
        compose.onNodeWithText("Preferences ready.").performScrollTo().assertIsDisplayed()
        val toggle=compose.onNodeWithContentDescription("Reduce motion")
        toggle.performScrollTo()
        val initiallyOn=toggle.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ToggleableState] == androidx.compose.ui.state.ToggleableState.On
        if(!initiallyOn) {
            toggle.performScrollTo().performClick()
            compose.waitUntil(10000) { runCatching { compose.onNodeWithText("Preferences saved.").assertExists(); true }.getOrDefault(false) }
            compose.onNodeWithText("Preferences saved.").performScrollTo().assertIsDisplayed()
        }
        try {
            open()
            clickTag("roll-dice")
            assertTrue(text("dice-total").substringAfter("Total: ").toInt() in 1..20)
            compose.onNodeWithText("Rolling dice…").assertDoesNotExist()
        } finally {
            if(!initiallyOn) {
                compose.onNodeWithText("Back to Satchel").performScrollTo().performClick()
                toggle.performScrollTo().performClick()
                compose.waitUntil(10000) { runCatching { compose.onNodeWithText("Preferences saved.").assertExists(); true }.getOrDefault(false) }
            compose.onNodeWithText("Preferences saved.").performScrollTo().assertIsDisplayed()
            }
        }
    }
    @Test fun independentFeedbackTogglesDoNotBlockRoll() {
        open()
        val sound=compose.onNodeWithContentDescription("Roll sound")
        val tactile=compose.onNodeWithContentDescription("Tactile feedback")
        fun ready() {
            compose.waitUntil(10000) { runCatching { sound.assertIsEnabled(); tactile.assertIsEnabled(); true }.getOrDefault(false) }
        }
        fun isOn(node: SemanticsNodeInteraction)=node.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ToggleableState]==androidx.compose.ui.state.ToggleableState.On
        ready()
        val oldSound=isOn(sound)
        val oldTactile=isOn(tactile)
        try {
            if(oldSound) { sound.performScrollTo().performClick(); ready() }
            if(oldTactile) { tactile.performScrollTo().performClick(); ready() }
            sound.assertIsOff()
            tactile.assertIsOff()
            clickTag("roll-dice")
            assertTrue(text("dice-total").substringAfter("Total: ").toInt() in 1..20)
            compose.activityRule.scenario.recreate()
            ready()
            sound.assertIsOff()
            tactile.assertIsOff()
        } finally {
            ready()
            if(isOn(sound)!=oldSound) { sound.performScrollTo().performClick(); ready() }
            if(isOn(tactile)!=oldTactile) { tactile.performScrollTo().performClick(); ready() }
        }
    }
    @Test fun settledDiceMatchResolvedValues() {
        open()
        clickTag("die-100")
        compose.onNodeWithContentDescription("Increase Quantity").performScrollTo().performClick()
        clickTag("roll-dice")
        val faces=text("dice-faces").substringAfter("Faces: ").split(", ")
        assertEquals(2,faces.size)
        compose.onNodeWithText("2D100 result").assertExists()
        assertEquals(faces.sumOf { it.toInt() },text("dice-total").substringAfter("Total: ").toInt())
        compose.onNodeWithText("Subtotal: ${faces.sumOf { it.toInt() }} • Modifier: 0").assertExists()
        faces.forEachIndexed { index,face ->
            compose.onNodeWithTag("settled-face-$index").assertTextEquals(face)
        }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("2D100 result").assertExists()
        assertEquals(faces.sumOf { it.toInt() },text("dice-total").substringAfter("Total: ").toInt())
        faces.forEachIndexed { index,face ->
            compose.onNodeWithTag("settled-face-$index").assertTextEquals(face)
        }
    }
    @Test fun historyRecordsOnceAndSurvivesRecreation() {
        open()
        clickTag("open-history")
        compose.waitUntil(10000) { !compose.onNodeWithText("Saving or loading history…").isDisplayed() }
        if(compose.onAllNodesWithText("Clear history").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Clear history").performScrollTo().performClick()
            compose.onNodeWithText("Clear",useUnmergedTree=true).performClick()
            compose.waitUntil(10000) { compose.onNodeWithText("No rolls recorded.").isDisplayed() }
        }
        compose.onNodeWithText("Back to dice").performScrollTo().performClick()
        clickTag("roll-dice")
        val first=text("dice-total")
        clickTag("roll-dice")
        val second=text("dice-total")
        clickTag("open-history")
        compose.waitUntil(10000) { runCatching { text("history-total-0")==second }.getOrDefault(false) }
        assertEquals(second,text("history-total-0"))
        assertEquals(first,text("history-total-1"))
        compose.onNodeWithTag("history-entry-2").assertDoesNotExist()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { runCatching { text("history-total-0")==second }.getOrDefault(false) }
        assertEquals(second,text("history-total-0"))
        compose.onNodeWithText("Clear history").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(first,text("history-total-1"))
        compose.onNodeWithText("Clear history").performScrollTo().performClick()
        compose.onNodeWithText("Clear",useUnmergedTree=true).performClick()
        compose.waitUntil(10000) { compose.onNodeWithText("No rolls recorded.").isDisplayed() }
        compose.onNodeWithText("Back to dice").performClick()
        assertEquals(second,text("dice-total"))
        clickTag("roll-dice")
        val third=text("dice-total")
        compose.onNodeWithText("Back to Satchel").performScrollTo().performClick()
        open()
        clickTag("open-history")
        compose.waitUntil(10000) { runCatching { text("history-total-0")==third }.getOrDefault(false) }
        compose.onNodeWithTag("history-entry-1").assertDoesNotExist()
    }
    @Test fun recreationRetainsResolvedFaces() {
        open()
        clickTag("roll-dice")
        val before=text("dice-faces")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("dice-faces").assertExists()
        assertEquals(before,text("dice-faces"))
    }
}
