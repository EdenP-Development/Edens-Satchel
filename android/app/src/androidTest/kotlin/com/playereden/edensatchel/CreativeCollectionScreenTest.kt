package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.playereden.edensatchel.core.CreativeCollectionCodec
import com.playereden.edensatchel.core.PlayerPresetsCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreativeCollectionScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }
    private fun awaitText(text:String) { compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() } }
    private fun saved() { awaitText("Collection saved locally.") }
    @Test fun createCategorizeRecreateAndRemove() {
        click("open-creative")
        awaitText("Collection ready.")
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
        compose.waitUntil(10000) { runCatching { compose.onNodeWithTag("property-value-5").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text=="2d6" }.getOrDefault(false) }
        compose.onNodeWithTag("property-value-0").assertTextContains("25")
        click("save-creation")
        saved()
        val file=java.io.File(compose.activity.filesDir,"creative.record")
        val id=CreativeCollectionCodec.decode(file.readText().split('\n',limit=3)[2]).entries.single { it.name==name }.id
        compose.activityRule.scenario.recreate()
        awaitText("Collection ready.")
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
    @Test fun savedPresetSurvivesRecreationAndRemovalDoesNotChangeCreation() {
        val suffix=System.nanoTime().toString()
        val presetName="QA preset "+suffix
        val creationName="QA asset "+suffix
        fun presets()=PlayerPresetsCodec.decode(java.io.File(compose.activity.filesDir,"player-presets.record").readText().split('\n',limit=3)[2])
        fun creations()=CreativeCollectionCodec.decode(java.io.File(compose.activity.filesDir,"creative.record").readText().split('\n',limit=3)[2])
        click("open-creative")
        awaitText("Collection ready.")
        click("new-creation")
        click("add-property")
        compose.onNodeWithTag("property-label-0").performScrollTo().performTextInput("Luck")
        compose.onNodeWithTag("property-value-0").performScrollTo().performTextInput("2d6")
        click("save-player-preset")
        compose.onNodeWithTag("custom-preset-name").performTextInput(presetName)
        compose.onNodeWithTag("confirm-save-preset").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("confirm-save-preset").fetchSemanticsNodes().isEmpty() }
        val id=presets().entries.single { it.name==presetName }.id
        assertEquals("2d6",presets().entries.single { it.id==id }.properties.single().value)
        compose.onNodeWithText("Cancel editing").performScrollTo().performClick()
        compose.onNodeWithText("Discard").performClick()
        compose.activityRule.scenario.recreate()
        awaitText("Collection ready.")
        click("new-creation")
        compose.onNodeWithTag("creation-name").performScrollTo().performTextInput(creationName)
        click("apply-player-preset-"+id)
        compose.onNodeWithTag("property-value-0").performScrollTo().assertTextContains("2d6")
        compose.onNodeWithTag("property-value-0").performTextReplacement("3d6")
        click("apply-player-preset-"+id)
        compose.onNodeWithTag("property-value-0").assertTextContains("3d6")
        click("save-creation")
        saved()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("new-creation").fetchSemanticsNodes().isNotEmpty() }
        val asset=creations().entries.single { it.name==creationName }
        assertEquals("3d6",asset.properties.single().value)
        assertEquals("2d6",presets().entries.single { it.id==id }.properties.single().value)
        click("manage-player-presets")
        compose.onNodeWithText("Remove "+presetName).performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(presets().entries.any { it.id==id })
        compose.onNodeWithText("Remove "+presetName).performScrollTo().performClick()
        compose.onNodeWithText("Remove preset").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Remove "+presetName).fetchSemanticsNodes().isEmpty() }
        assertTrue(presets().entries.none { it.id==id })
        assertEquals(asset,creations().entries.single { it.id==asset.id })
        click("remove-creation-"+asset.id)
        compose.onNodeWithText("Remove",useUnmergedTree=true).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(creationName).fetchSemanticsNodes().isEmpty() }
    }
}
