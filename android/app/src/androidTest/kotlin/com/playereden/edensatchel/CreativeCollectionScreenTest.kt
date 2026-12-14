package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.playereden.edensatchel.core.CreativeCollectionCodec
import org.junit.Rule
import org.junit.Test

class CreativeCollectionScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }
    private fun saved() { compose.waitUntil(10000) { compose.onNodeWithText("Collection saved locally.").isDisplayed() } }
    @Test fun createCategorizeRecreateAndRemove() {
        click("open-creative")
        compose.waitUntil(10000) { compose.onNodeWithText("Collection ready.").isDisplayed() }
        val name="QA-miniature-"+System.nanoTime()
        click("new-creation")
        compose.onNodeWithTag("creation-name").performTextInput(name)
        click("creation-kind")
        compose.onNodeWithText("Miniatures and creatures").performClick()
        compose.onNodeWithTag("creation-notes").performScrollTo().performTextInput("Painted miniature")
        click("creation-preset")
        compose.onNodeWithTag("preset-CREATURE").performClick()
        compose.onNodeWithTag("property-value-0").performScrollTo().performTextInput("25")
        click("add-property")
        compose.onNodeWithTag("property-label-5").performScrollTo().performTextInput("Custom luck")
        compose.onNodeWithTag("property-value-5").performScrollTo().performTextInput("2d6")
        click("creation-preset")
        compose.onNodeWithTag("preset-CREATURE").performClick()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithTag("property-value-5").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text=="2d6" }
        compose.onNodeWithTag("property-value-0").assertTextContains("25")
        click("save-creation")
        saved()
        val file=java.io.File(compose.activity.filesDir,"creative.record")
        val id=CreativeCollectionCodec.decode(file.readText().split('\n',limit=3)[2]).entries.single { it.name==name }.id
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithText("Collection ready.").isDisplayed() }
        compose.onNodeWithText(name).assertExists()
        compose.onNodeWithText("Miniatures and creatures").assertExists()
        compose.onNodeWithText("Painted miniature").assertExists()
        compose.onNodeWithText("Health: 25").assertExists()
        compose.onNodeWithText("Custom luck: 2d6").assertExists()
        click("remove-creation-"+id)
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText(name).assertExists()
        click("remove-creation-"+id)
        compose.onNodeWithText("Remove",useUnmergedTree=true).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isEmpty() }
    }
}
