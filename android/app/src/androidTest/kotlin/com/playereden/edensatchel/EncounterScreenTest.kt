package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class EncounterScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }
    private fun saved() { compose.waitUntil(10000) { compose.onNodeWithText("Encounter saved locally.").isDisplayed() } }
    private fun add(name:String,initiative:String) {
        click("new-participant")
        compose.onNodeWithTag("participant-name").performTextInput(name)
        compose.onNodeWithTag("participant-initiative").performTextReplacement(initiative)
        click("save-participant")
        saved()
        compose.onNodeWithText(name).assertExists()
    }
    @Test fun turnProgressionAndRecreation() {
        click("open-encounter")
        compose.waitUntil(10000) { compose.onNodeWithText("Encounter ready.").isDisplayed() }
        add("QA-Rook","12")
        add("QA-Mira","18")
        click("begin-encounter")
        saved()
        compose.onNodeWithTag("encounter-current").assertTextEquals("Current turn: QA-Mira")
        click("next-turn")
        saved()
        compose.onNodeWithTag("encounter-current").assertTextEquals("Current turn: QA-Rook")
        click("next-turn")
        saved()
        compose.onNodeWithTag("encounter-round").assertTextEquals("Round 2")
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithText("Encounter ready.").isDisplayed() }
        compose.onNodeWithTag("encounter-round").assertTextEquals("Round 2")
        click("previous-turn")
        saved()
        compose.onNodeWithTag("encounter-round").assertTextEquals("Round 1")
        click("stop-encounter")
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("encounter-round").assertExists()
        click("stop-encounter")
        compose.onAllNodesWithText("End encounter").filter(hasClickAction()).onLast().performClick()
        saved()
        compose.onNodeWithTag("begin-encounter").assertExists()
    }
}
