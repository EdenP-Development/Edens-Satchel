package com.playereden.edensatchel

import com.playereden.edensatchel.core.CreativeImageRef
import org.junit.Assert.*
import org.junit.Test

class CreativeImageRequestTest {
    private val ref=CreativeImageRef("a".repeat(64))
    private fun request()=CreativeImageRequest<String>("request-a","draft-a")
    @Test fun pickerCancellationDoesNotAttach() {
        val cancelled=request().selected("request-a",null)
        assertFalse(cancelled.busy)
        assertNull(cancelled.attachment)
        assertEquals(ImageRequestPhase.FINISHED,cancelled.phase)
    }
    @Test fun selectionCanWaitForCollectionReadiness() {
        val selected=request().selected("request-a","temporary-input")
        assertTrue(selected.busy)
        assertEquals("temporary-input",selected.source)
        assertEquals(ImageRequestPhase.SELECTED,selected.phase)
    }
    @Test fun processingDropsTemporarySource() {
        val processing=request().selected("request-a","temporary-input").started("request-a")
        assertEquals(ImageRequestPhase.PROCESSING,processing.phase)
        assertNull(processing.source)
        assertTrue(processing.busy)
    }
    @Test fun completionRetainsRequestAndDraftIdentityUntilConsumed() {
        val completed=request().selected("request-a","temporary-input").started("request-a").completed("request-a",ref)
        assertEquals(CreativeImageAttachment("request-a","draft-a",ref),completed.attachment)
        assertTrue(completed.busy)
        assertNull(completed.source)
    }
    @Test fun staleCallbacksCannotAlterOtherRequest() {
        val picking=CreativeImageRequest<String>("request-b","draft-b")
        assertEquals(picking,picking.selected("request-a","temporary-input"))
        val processing=picking.selected("request-b","other").started("request-b")
        assertEquals(processing,processing.completed("request-a",ref))
    }
    @Test fun duplicateCallbacksAndFailedDecodeCannotAttach() {
        val processing=request().selected("request-a","temporary-input").started("request-a")
        assertEquals(processing,processing.selected("request-a","other"))
        val failed=processing.completed("request-a",null)
        assertFalse(failed.busy)
        assertNull(failed.attachment)
        assertEquals(failed,failed.completed("request-a",ref))
    }
    @Test fun unavailableCollectionRejectsSelectionOrCompletedImage() {
        val selected=request().selected("request-a","temporary-input")
        val rejected=selected.rejected("request-a","Unavailable")
        assertNull(rejected.source)
        assertFalse(rejected.busy)
        val completed=selected.started("request-a").completed("request-a",ref)
        val blocked=completed.rejected("request-a","Unavailable")
        assertNull(blocked.attachment)
        assertFalse(blocked.busy)
    }
}
