package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class CounterScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }
    private fun ready() {
        compose.waitUntil(10000) { compose.onNodeWithText("Saved locally.").isDisplayed() }
    }
    @Test fun countersIndependentAndRecreated() {
        click("open-counters")
        ready()
        // Unique fixture names; existing records are never cleared.
        val name="QA-"+System.nanoTime()
        click("add-counter")
        compose.onNodeWithTag("counter-name").performTextInput(name)
        compose.onNodeWithTag("counter-initial").performTextReplacement("20")
        compose.onNodeWithText("Create").performClick()
        ready()
        val file=java.io.File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir,"table-counters.record")
        val before=file.readText()
        val board=com.playereden.edensatchel.core.CounterBoardCodec.decode(before.split('\n',limit=3)[2])
        val item=board.entries.single { it.name==name }
        try {
            compose.onNodeWithContentDescription("Decrease counter "+item.id).performScrollTo().performClick()
            ready()
            compose.onNodeWithTag("counter-value-"+item.id).assertTextEquals("19")
            compose.activityRule.scenario.recreate()
            ready()
            compose.onNodeWithTag("counter-value-"+item.id).assertTextEquals("19")
            val after=com.playereden.edensatchel.core.CounterBoardCodec.decode(file.readText().split('\n',limit=3)[2])
            assertEquals(board.adjust(item.id,-1),after)
        } finally {
            compose.onNodeWithText("Remove "+name).performScrollTo().performClick()
            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithTag("counter-value-"+item.id).assertExists()
            compose.onNodeWithText("Remove "+name).performScrollTo().performClick()
            compose.onNodeWithText("Remove",useUnmergedTree=true).performClick()
            ready()
            compose.onNodeWithTag("counter-value-"+item.id).assertDoesNotExist()
        }
    }
}
