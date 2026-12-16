package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.playereden.edensatchel.core.TableInventoryCodec
import org.junit.Rule
import org.junit.Test

class InventoryScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }
    private fun saved() { compose.waitUntil(10000) { compose.onNodeWithText("Inventory saved locally.").isDisplayed() } }
    @Test fun createAdjustRecreateAndDelete() {
        click("open-inventory")
        compose.waitUntil(10000) { compose.onNodeWithText("Inventory ready.").isDisplayed() }
        val name="QA-torch-"+System.nanoTime()
        click("new-item")
        compose.onNodeWithTag("inventory-name").performTextInput(name)
        compose.onNodeWithTag("inventory-quantity").performTextReplacement("4")
        compose.onNodeWithTag("inventory-category").performScrollTo().performTextInput("Supplies")
        click("save-item")
        saved()
        val file=java.io.File(compose.activity.filesDir,"inventory.record")
        val id=TableInventoryCodec.decode(file.readText().split('\n',limit=3)[2]).entries.single { it.name==name }.id
        compose.onNodeWithContentDescription("Increase item "+id).performScrollTo().performClick()
        saved()
        compose.onNodeWithTag("item-quantity-"+id).assertTextEquals("5")
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onNodeWithText("Inventory ready.").isDisplayed() }
        compose.onNodeWithTag("item-quantity-"+id).assertTextEquals("5")
        click("delete-item-"+id)
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("item-quantity-"+id).assertExists()
        click("delete-item-"+id)
        compose.onNodeWithText("Delete",useUnmergedTree=true).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("item-quantity-"+id).fetchSemanticsNodes().isEmpty() }
    }
}
