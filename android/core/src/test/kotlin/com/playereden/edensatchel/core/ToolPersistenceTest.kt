package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class ToolPersistenceTest {
    private class FaultBackend(var bytes: ByteArray?=null): RecordBackend {
        var failRead=false
        var failWrite=false
        var writes=0
        override fun read(maxBytes:Int):ByteArray? {
            if(failRead) throw java.io.IOException("read")
            return bytes?.copyOf()
        }
        override fun replace(bytes:ByteArray) {
            if(failWrite) throw java.io.IOException("write")
            this.bytes=bytes.copyOf()
            writes++
        }
    }
    private fun history(b:FaultBackend)=LocalStore(b,1,RollHistoryCodec,{emptyList()},{it.size<=30},8192)
    private fun board(b:FaultBackend)=LocalStore(b,1,CounterBoardCodec,{CounterBoard()},{true})
    private fun prefs(b:FaultBackend)=LocalStore(b,1,PreferencesCodec,{Preferences()},{true})
    private val roll=RollResult(RollRequest(Die.D100,2,-3),listOf(100,1))
    @Test fun historyWriteFailureKeepsPreviousRecord() {
        val b=FaultBackend()
        val s=history(b)
        assertEquals(WriteStatus.OK,s.write(listOf(roll)))
        val before=b.bytes!!.copyOf()
        b.failWrite=true
        assertEquals(WriteStatus.UNAVAILABLE,s.write(emptyList()))
        assertArrayEquals(before,b.bytes)
        assertEquals(listOf(roll),history(b).read().value)
    }
    @Test fun invalidHistoryCannotBeCleared() {
        val bytes="eden-local\n1\n20:0:99".toByteArray()
        val b=FaultBackend(bytes)
        assertEquals(ReadStatus.INVALID,history(b).read().status)
        assertEquals(WriteStatus.BLOCKED,history(b).write(emptyList()))
        assertArrayEquals(bytes,b.bytes)
        assertEquals(0,b.writes)
    }
    @Test fun futureCounterVersionCannotBeReplaced() {
        val bytes="eden-local\n2\nunknown".toByteArray()
        val b=FaultBackend(bytes)
        assertEquals(ReadStatus.UNSUPPORTED,board(b).read().status)
        assertEquals(WriteStatus.BLOCKED,board(b).write(CounterBoard().add("HP",20)))
        assertArrayEquals(bytes,b.bytes)
    }
    @Test fun unreadablePreferencesAreNotRewritten() {
        val b=FaultBackend()
        assertEquals(WriteStatus.OK,prefs(b).write(Preferences(true,false,false)))
        val before=b.bytes!!.copyOf()
        b.failRead=true
        assertEquals(ReadStatus.UNAVAILABLE,prefs(b).read().status)
        assertEquals(WriteStatus.BLOCKED,prefs(b).write(Preferences()))
        assertArrayEquals(before,b.bytes)
        b.failRead=false
        assertEquals(Preferences(true,false,false),prefs(b).read().value)
    }
    @Test fun maximumHistoryRoundTripsThroughFreshOwner() {
        val b=FaultBackend()
        val maximum=List(30){RollResult(RollRequest(Die.D100,20,-999),List(20){100})}
        assertEquals(WriteStatus.OK,history(b).write(maximum))
        assertEquals(ReadResult(ReadStatus.OK,maximum),history(b).read())
    }
    @Test fun independentRecordsRemainIndependent() {
        val h=FaultBackend()
        val c=FaultBackend()
        val p=FaultBackend()
        val counters=CounterBoard().add("Health",20)
        assertEquals(WriteStatus.OK,history(h).write(listOf(roll)))
        assertEquals(WriteStatus.OK,board(c).write(counters))
        assertEquals(WriteStatus.OK,prefs(p).write(Preferences(true,false,true)))
        assertEquals(WriteStatus.OK,history(h).write(emptyList()))
        assertEquals(counters,board(c).read().value)
        assertEquals(Preferences(true,false,true),prefs(p).read().value)
        assertEquals(ReadResult(ReadStatus.OK,emptyList<RollResult>()),history(h).read())
    }
}
