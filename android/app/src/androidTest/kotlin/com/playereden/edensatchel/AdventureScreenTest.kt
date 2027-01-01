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
        compose.waitUntil(10000) { compose.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performScrollTo().assertIsEnabled().performClick()
    }
    private fun scene(title:String) {
        // Wait for actual scene identity; library rows can also contain the scene title.
        compose.waitUntil(10000) { compose.onAllNodes(hasTestTag("adventure-scene") and hasText(title)).fetchSemanticsNodes().size == 1 }
        compose.onNodeWithTag("adventure-scene").performScrollTo().assertTextEquals(title)
    }
    @Test fun journeyPersistsThroughRecreation() {
        val lanternKey=BuiltInAdventures.lanternKey
        assertEquals(R.drawable.lantern_road_crossroads,builtInSceneArt(lanternKey,"crossroads"))
        assertEquals(R.drawable.lantern_road_bridge,builtInSceneArt(lanternKey,"bridge"))
        assertNull(builtInSceneArt(lanternKey.copy(digest="0".repeat(64)),"crossroads"))
        assertNull(builtInSceneArt(lanternKey.copy(revision=lanternKey.revision+1),"bridge"))
        assertNull(builtInSceneArt(lanternKey,"sanctuary"))
        val file=File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir,"adventure-preview.record")
        // Fresh instrumentation installation only; never erase an existing run.
        assertFalse("Expected fresh disposable adventure slot",file.exists())
        click("open-adventure")
        compose.waitUntil(10000) { compose.onAllNodesWithText("Ready to begin.").fetchSemanticsNodes().isNotEmpty() }
        click("start-adventure")
        scene("The Crossroads")
        compose.onNodeWithTag("adventure-scene-art").assertExists()
        click("adventure-choice-help")
        scene("The Old Bridge")
        compose.onNodeWithTag("adventure-scene-art").assertExists()
        compose.onNodeWithText("Lantern: 1").performScrollTo().assertExists()
        val before=file.readBytes()
        val codec=AdventureRunCodec(PreviewAdventure.definition)
        val run=codec.decode(before.decodeToString().split('\n',limit=3)[2])
        assertEquals(1L,run.revision)
        assertEquals(1,run.inventory["lantern"])
        compose.activityRule.scenario.recreate()
        scene("The Old Bridge")
        compose.onNodeWithTag("adventure-scene-art").assertExists()
        assertArrayEquals(before,file.readBytes())
        click("adventure-choice-passage")
        scene("The Hidden Sanctuary")
        compose.onNodeWithTag("adventure-scene-art").assertDoesNotExist()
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
        val breakfast=BuiltInAdventures.breakfast
        val key=com.playereden.edensatchel.core.AdventureKey.of(breakfast)
        val breakfastCodec=AdventureRunCodec(breakfast)
        val endings=listOf(
            Triple(listOf("waffles","listen","negotiate"),"The Great Brunch","feast"),
            Triple(listOf("waffles","support"),"The Square Kingdom","waffle-end"),
            Triple(listOf("pancakes","support"),"The Round Kingdom","pancake-end"),
            Triple(listOf("leave"),"A Quiet Morning","quiet")
        )
        val saved=linkedMapOf<File,ByteArray>()
        val ids=mutableSetOf<String>()
        endings.forEachIndexed { slot,(actions,title,ending) ->
            compose.onNodeWithText("Back to adventures").performScrollTo().performClick()
            click("start-breakfast")
            scene("The Breakfast Square")
            compose.onNodeWithTag("adventure-scene-art").assertDoesNotExist()
            actions.forEachIndexed { index,choice ->
                if(slot==2&&index==1) compose.onNodeWithTag("adventure-choice-negotiate").assertDoesNotExist()
                click("adventure-choice-"+choice)
                if(choice=="listen") {
                    scene("The Round Table")
                    compose.onNodeWithText("Breakfast token: 1").performScrollTo().assertExists()
                }
            }
            scene(title)
            val record=File(file.parentFile,"adventure-"+key.id+"-"+key.revision+"-"+key.digest+"-"+slot+".record")
            val bytes=record.readBytes()
            val journey=breakfastCodec.decode(bytes.decodeToString().split('\n',limit=3)[2])
            assertEquals(ending,journey.sceneId)
            assertEquals(actions.size.toLong(),journey.revision)
            assertTrue(ids.add(journey.id))
            assertTrue(journey.inventory.isEmpty())
            if(slot==0) {
                assertEquals(true,journey.flags["heard-waffles"])
                assertEquals(true,journey.flags["heard-pancakes"])
            }
            saved[record]=bytes
            saved.forEach { (f,b) -> assertArrayEquals(b,f.readBytes()) }
            assertArrayEquals(original,file.readBytes())
            assertArrayEquals(secondBytes,second.readBytes())
        }
        compose.activityRule.scenario.recreate()
        scene("A Quiet Morning")
        saved.forEach { (f,b) -> assertArrayEquals(b,f.readBytes()) }
    }
}
