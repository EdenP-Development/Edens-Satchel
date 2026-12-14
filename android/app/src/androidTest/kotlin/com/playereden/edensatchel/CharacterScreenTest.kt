package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class CharacterScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }
    @Test fun createAndRecreateCharacter() {
        click("open-characters")
        compose.waitUntil(10000) { compose.onNodeWithText("Ready.").isDisplayed() }
        val name="QA-character-"+System.nanoTime()
        click("new-character")
        compose.onNodeWithTag("character-name").performTextInput(name)
        compose.onNodeWithTag("character-notes").performScrollTo().performTextInput("Local journal")
        click("add-attribute")
        compose.onNodeWithTag("attribute-label-0").performScrollTo().performTextInput("Health")
        compose.onNodeWithTag("attribute-value-0").performScrollTo().performTextInput("7/12")
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithText("Ready.").isDisplayed() }
        compose.onNodeWithTag("character-name").assertTextContains(name)
        compose.onNodeWithTag("attribute-value-0").assertTextContains("7/12")
        click("save-character")
        compose.waitUntil(10000) { compose.onNodeWithText("Character saved locally.").isDisplayed() }
        compose.onNodeWithText(name).assertExists()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithText("Ready.").isDisplayed() }
        compose.onNodeWithText(name).assertExists()
        compose.onNodeWithText("Health: 7/12").assertExists()
        compose.onNodeWithText("Local journal").assertExists()
        val file=java.io.File(compose.activity.filesDir,"characters.record")
        val library=com.playereden.edensatchel.core.CharacterLibraryCodec.decode(file.readText().split('\n',limit=3)[2])
        val id=library.entries.single { it.name==name }.id
        click("edit-character-"+id)
        compose.onNodeWithTag("character-notes").performScrollTo().performTextReplacement("Updated journal")
        click("save-character")
        compose.waitUntil(10000) { compose.onNodeWithText("Character saved locally.").isDisplayed() }
        compose.onNodeWithText("Updated journal").assertExists()
        click("delete-character-"+id)
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText(name).assertExists()
        click("delete-character-"+id)
        compose.onNodeWithText("Delete",useUnmergedTree=true).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(name).assertDoesNotExist()
    }
}
