package com.playereden.edensatchel

import com.playereden.edensatchel.core.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class BackupDocumentTest {
    private val bytes=SatchelBackup.encode(SatchelSnapshot(CounterBoard().add("HP",20),emptyList(),Preferences()))
    @Test fun exactReadbackRequired() {
        val out=ByteArrayOutputStream()
        assertTrue(BackupDocument.writeAndVerify(bytes,{out},{ByteArrayInputStream(out.toByteArray())}))
        assertFalse(BackupDocument.writeAndVerify(bytes,{ByteArrayOutputStream()},{ByteArrayInputStream(byteArrayOf(0))}))
    }
    @Test fun rejectsInvalidBeforeOpeningOutput() {
        var opened=false
        assertFalse(BackupDocument.writeAndVerify(byteArrayOf(1),{opened=true;ByteArrayOutputStream()},{null}))
        assertFalse(opened)
    }
    @Test fun previewRetainsExactInspectedBytes() {
        val source=bytes.copyOf()
        val candidate=ValidatedBackup.from(source)
        source.fill(0)
        assertEquals(1,candidate.preview.counterCount)
        assertArrayEquals(bytes,candidate.confirmedBytes())
        candidate.confirmedBytes().fill(0)
        assertArrayEquals(bytes,candidate.confirmedBytes())
    }
    @Test fun readOnlyPreviewRejectsMalformedAndOversized() {
        assertEquals(1,BackupDocument.readValidated(ByteArrayInputStream(bytes)).preview.counterCount)
        assertTrue(runCatching { BackupDocument.readValidated(ByteArrayInputStream(byteArrayOf(1))) }.isFailure)
        assertTrue(runCatching { BackupDocument.readValidated(ByteArrayInputStream(ByteArray(SatchelBackup.MAX_BYTES+1))) }.isFailure)
    }
    @Test fun boundedReadAndMissingProvider() {
        assertTrue(runCatching { BackupDocument.readBounded(ByteArrayInputStream(ByteArray(SatchelBackup.MAX_BYTES+1))) }.isFailure)
        assertFalse(BackupDocument.writeAndVerify(bytes,{null},{null}))
    }
}
