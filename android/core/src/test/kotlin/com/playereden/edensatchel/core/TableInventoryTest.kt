package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class TableInventoryTest {
    @Test fun independentItemsAndRoundtrip() {
        val bag=TableInventory().add("Potion",3,"Supplies","Healing\nOptional").add("Potion",0).add("Åsa 🐉",1)
        assertEquals(bag,TableInventoryCodec.decode(TableInventoryCodec.encode(bag)))
        assertEquals(TableInventory(),TableInventoryCodec.decode("1"))
        assertEquals(listOf(1L,2L,3L),bag.entries.map { it.id })
        assertEquals(0,bag.entries[1].quantity)
    }
    @Test fun boundedAdjustmentAndEditing() {
        val bag=TableInventory().add("Coin",1).add("Rope",2)
        assertEquals(0,bag.adjust(1,Int.MIN_VALUE).entries.first().quantity)
        assertEquals(999999,bag.adjust(1,Int.MAX_VALUE).entries.first().quantity)
        val edited=bag.update(bag.entries.first().copy(name="Gold"))
        assertEquals("Gold",edited.entries.first().name)
        assertEquals(bag.entries[1],edited.entries[1])
    }
    @Test fun deletionPreservesIdentity() {
        val bag=TableInventory().add("A").add("B").remove(1).add("C")
        assertEquals(listOf(2L,3L),bag.entries.map { it.id })
        assertEquals(4L,bag.nextId)
        assertTrue(runCatching { bag.remove(1) }.isFailure)
    }
    @Test fun rejectMalformedAndOverCapacity() {
        assertTrue(runCatching { TableInventory().add(" ") }.isFailure)
        assertTrue(runCatching { TableInventory().add("A",-1) }.isFailure)
        assertTrue(runCatching { TableInventory().add("\uD800") }.isFailure)
        assertTrue(runCatching { TableInventoryCodec.decode("2\n1:1:/w==::") }.isFailure)
        assertTrue(runCatching { TableInventoryCodec.decode("1\n1:1:QQ==::") }.isFailure)
        val full=(1..128).fold(TableInventory()) { bag,i->bag.add("Item "+i) }
        assertTrue(runCatching { full.add("Extra") }.isFailure)
    }
    @Test fun localStoreRoundtripAndInvalidProtection() {
        class Backend(var bytes:ByteArray?=null):RecordBackend {
            override fun read(maxBytes:Int)=bytes
            override fun replace(bytes:ByteArray) { this.bytes=bytes }
        }
        val backend=Backend()
        fun store()=LocalStore(backend,1,TableInventoryCodec,{TableInventory()},{true},524288)
        val bag=TableInventory().add("Torch",4)
        assertEquals(WriteStatus.OK,store().write(bag))
        assertEquals(bag,store().read().value)
        val invalid="bad inventory".toByteArray()
        backend.bytes=invalid
        assertEquals(ReadStatus.INVALID,store().read().status)
        assertEquals(WriteStatus.BLOCKED,store().write(bag))
        assertArrayEquals(invalid,backend.bytes)
    }
}
