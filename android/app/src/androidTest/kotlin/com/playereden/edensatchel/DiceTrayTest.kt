package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class DiceTrayTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun open() {
        compose.waitUntil(10000) { compose.onNodeWithTag("open-dice").isDisplayed() }
        compose.onNodeWithTag("open-dice").performClick()
    }
    private fun clickTag(tag: String) {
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
    @Test fun recreationRetainsResolvedFaces() {
        open()
        clickTag("roll-dice")
        val before=text("dice-faces")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("dice-faces").assertExists()
        assertEquals(before,text("dice-faces"))
    }
}
