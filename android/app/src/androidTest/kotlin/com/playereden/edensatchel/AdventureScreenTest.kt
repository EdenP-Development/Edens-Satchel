package com.playereden.edensatchel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import com.playereden.edensatchel.core.AdventureRunCodec
import java.io.File

class AdventureScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private fun click(tag:String) {
        compose.waitUntil(10000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performScrollTo().assertIsEnabled().performClick()
    }
    private fun scene(title:String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("adventure-scene").performScrollTo().assertTextEquals(title)
    }
    @Test fun journeyPersistsThroughRecreation() {
        val file=File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir,"adventure-preview.record")
        // Fresh instrumentation installation only; never erase an existing run.
        assertFalse("Expected fresh disposable adventure slot",file.exists())
        click("open-adventure")
        compose.waitUntil(10000) { compose.onAllNodesWithText("Ready to begin.").fetchSemanticsNodes().isNotEmpty() }
        click("start-adventure")
        scene("The Crossroads")
        click("adventure-choice-help")
        scene("The Old Bridge")
        compose.onNodeWithText("Lantern: 1").performScrollTo().assertExists()
        val before=file.readBytes()
        val codec=AdventureRunCodec(PreviewAdventure.definition)
        val run=codec.decode(before.decodeToString().split('\n',limit=3)[2])
        assertEquals(1L,run.revision)
        assertEquals(1,run.inventory["lantern"])
        compose.activityRule.scenario.recreate()
        scene("The Old Bridge")
        assertArrayEquals(before,file.readBytes())
        click("adventure-choice-passage")
        scene("The Hidden Sanctuary")
        compose.onNodeWithText("Adventure complete").performScrollTo().assertExists()
        val end=codec.decode(file.readText().split('\n',limit=3)[2])
        assertEquals(2L,end.revision)
        assertEquals("sanctuary",end.sceneId)
        val original=file.readBytes()
        val second=File(file.parentFile,"adventure-preview-slot-1.record")
        assertFalse("Expected empty second slot",second.exists())
        compose.onNodeWithText("Back to adventures").performScrollTo().performClick()
        click("start-adventure")
        scene("The Crossroads")
        click("adventure-choice-walk")
        scene("The Old Bridge")
        compose.onNodeWithTag("adventure-choice-passage").assertDoesNotExist()
        click("adventure-choice-road")
        scene("Journey's End")
        val other=codec.decode(second.readText().split('\n',limit=3)[2])
        assertNotEquals(end.id,other.id)
        assertEquals("village",other.sceneId)
        assertEquals(2L,other.revision)
        assertTrue(other.inventory.isEmpty())
        assertArrayEquals(original,file.readBytes())
        val secondBytes=second.readBytes()
        compose.onNodeWithText("Back to adventures").performScrollTo().performClick()
        click("resume-adventure-0")
        scene("The Hidden Sanctuary")
        assertArrayEquals(original,file.readBytes())
        assertArrayEquals(secondBytes,second.readBytes())
    }
}
