package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class SatchelBackupTest {
    private val sample=SatchelSnapshot(CounterBoard().add("Élan: HP",20).add("Gold",-5),
        listOf(RollResult(RollRequest(Die.D20,2,2),listOf(17,8))),Preferences(true,false,true))
    @Test fun exactRoundTripAndPreview() {
        val bytes=SatchelBackup.encode(sample)
        assertEquals(sample,SatchelBackup.decode(bytes))
        assertEquals(BackupPreview(2,1,sample.preferences),SatchelBackup.preview(bytes))
        assertArrayEquals(bytes,SatchelBackup.encode(sample))
    }
    @Test fun emptySnapshot() {
        val empty=SatchelSnapshot(CounterBoard(),emptyList(),Preferences())
        assertEquals(empty,SatchelBackup.decode(SatchelBackup.encode(empty)))
    }
    @Test fun rejectsTamperingAndTruncation() {
        val bytes=SatchelBackup.encode(sample)
        val changed=bytes.copyOf()
        changed[changed.size-1]=if(changed.last()==48.toByte())49.toByte() else 48.toByte()
        assertTrue(runCatching { SatchelBackup.decode(changed) }.isFailure)
        assertTrue(runCatching { SatchelBackup.decode(bytes.copyOf(bytes.size-1)) }.isFailure)
    }
    @Test fun rejectsForeignFutureAndOversizedFiles() {
        val text=SatchelBackup.encode(sample).toString(Charsets.UTF_8)
        for (bytes in listOf("other".toByteArray(),text.replaceFirst("\n1\n","\n2\n").toByteArray(),
            ByteArray(SatchelBackup.MAX_BYTES+1),byteArrayOf(0xc3.toByte(),0x28))) {
            assertTrue(runCatching { SatchelBackup.decode(bytes) }.isFailure)
        }
    }
    @Test fun fullCapacityRoundTrip() {
        var board=CounterBoard()
        repeat(24) { board=board.add("Counter "+it,999999) }
        val maximum=SatchelSnapshot(board,List(30){RollResult(RollRequest(Die.D100,20,-999),List(20){100})},Preferences())
        assertEquals(maximum,SatchelBackup.decode(SatchelBackup.encode(maximum)))
    }
    @Test fun rejectsInvalidSectionEvenWithRecomputedChecksum() {
        val lines=SatchelBackup.encode(sample).toString(Charsets.UTF_8).split("\n").toMutableList()
        lines[3]="history:"+java.util.Base64.getEncoder().encodeToString("20:0:99".toByteArray())
        val body=lines.take(5).joinToString("\n")
        val hash=java.security.MessageDigest.getInstance("SHA-256").digest(body.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
        assertTrue(runCatching { SatchelBackup.decode((body+"\nsha256:"+hash).toByteArray()) }.isFailure)
    }
}
