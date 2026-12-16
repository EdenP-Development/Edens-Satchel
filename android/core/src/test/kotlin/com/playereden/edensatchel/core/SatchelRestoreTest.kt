package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class SatchelRestoreTest {
    private class Backend:RecordBackend {
        var bytes:ByteArray?=null
        var fail=false
        var interrupt=false
        override fun read(maxBytes:Int)=bytes?.copyOf()
        override fun replace(bytes:ByteArray) {
            if(interrupt) throw AssertionError("simulated process interruption")
            if(fail) throw java.io.IOException("write")
            this.bytes=bytes.copyOf()
        }
    }
    private class Fixture {
        val c=Backend(); val h=Backend(); val p=Backend(); val j=Backend()
        val old=SatchelSnapshot(CounterBoard().add("HP",20),emptyList(),Preferences())
        val next=SatchelSnapshot(CounterBoard().add("Gold",50),
            listOf(RollResult(RollRequest(Die.D6),listOf(4))),Preferences(true,false,false))
        fun owner()=SatchelRestore(LocalStore(c,1,CounterBoardCodec,{CounterBoard()},{true}),
            LocalStore(h,1,RollHistoryCodec,{emptyList()},{true}),LocalStore(p,1,PreferencesCodec,{Preferences()},{true}),j)
        init { assertEquals(RestoreStatus.APPLIED,owner().restore(SatchelBackup.encode(old))) }
        fun current()=SatchelBackup.decode(owner().export()!!)
    }
    @Test fun successfulReplacement() {
        val f=Fixture()
        assertEquals(RestoreStatus.APPLIED,f.owner().restore(SatchelBackup.encode(f.next)))
        assertEquals(f.next,f.current())
        assertEquals(RestoreStatus.NO_PENDING,f.owner().recover())
    }
    @Test fun invalidImportDoesNotModifyAnything() {
        val f=Fixture()
        val before=f.c.bytes!!.copyOf()
        assertEquals(RestoreStatus.INVALID,f.owner().restore(byteArrayOf(1)))
        assertArrayEquals(before,f.c.bytes)
        assertEquals(f.old,f.current())
    }
    @Test fun interruptedWriteRecoversOnFreshOwner() {
        val f=Fixture()
        f.h.interrupt=true
        assertTrue(runCatching { f.owner().restore(SatchelBackup.encode(f.next)) }.isFailure)
        f.h.interrupt=false
        assertNull(f.owner().export())
        assertEquals(RestoreStatus.RECOVERY_REQUIRED,f.owner().restore(SatchelBackup.encode(f.next)))
        assertEquals(RestoreStatus.RECOVERED,f.owner().recover())
        assertEquals(f.old,f.current())
        assertEquals(RestoreStatus.NO_PENDING,f.owner().recover())
    }
    @Test fun persistentFailureKeepsRecoveryPending() {
        val f=Fixture()
        f.p.fail=true
        assertEquals(RestoreStatus.RECOVERY_REQUIRED,f.owner().restore(SatchelBackup.encode(f.next)))
        assertNull(f.owner().export())
        assertEquals(RestoreStatus.RECOVERY_REQUIRED,f.owner().recover())
        f.p.fail=false
        assertEquals(RestoreStatus.RECOVERED,f.owner().recover())
        assertEquals(f.old,f.current())
    }
    @Test fun invalidJournalBlocksExportAndRestore() {
        val f=Fixture()
        f.j.bytes="broken".toByteArray()
        val before=f.c.bytes!!.copyOf()
        assertEquals(RestoreStatus.RECOVERY_REQUIRED,f.owner().recover())
        assertNull(f.owner().export())
        assertEquals(RestoreStatus.RECOVERY_REQUIRED,f.owner().restore(SatchelBackup.encode(f.next)))
        assertArrayEquals(before,f.c.bytes)
    }
    @Test fun invalidExistingRecordBlocksReplacement() {
        val f=Fixture()
        f.c.bytes="broken".toByteArray()
        assertEquals(RestoreStatus.BLOCKED,f.owner().restore(SatchelBackup.encode(f.next)))
        assertArrayEquals("broken".toByteArray(),f.c.bytes)
        assertNull(f.owner().export())
    }
}
