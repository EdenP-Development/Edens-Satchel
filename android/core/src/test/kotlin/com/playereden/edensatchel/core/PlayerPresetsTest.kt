package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class PlayerPresetsTest {
    private val fields=listOf(CreativeProperty("Health","12"),CreativeProperty("Mana","5"),CreativeProperty("Luck","2d6"))
    @Test fun snapshotAndRoundtrip() {
        val source=fields.toMutableList()
        val saved=PlayerPresets().add("My creature",source)
        source.clear()
        assertEquals(fields,saved.entries.single().properties)
        assertEquals(saved,PlayerPresetsCodec.decode(PlayerPresetsCodec.encode(saved)))
    }
    @Test fun additiveApplicationPreservesExistingValues() {
        val existing=listOf(CreativeProperty(" health ","99"))
        val result=PlayerPresets().add("Creature",fields).entries.single().applyTo(existing)
        assertEquals(existing+fields.drop(1),result)
        assertEquals(result,PlayerPresets().add("Creature",fields).entries.single().applyTo(result))
    }
    @Test fun uniqueNamesAndStableIds() {
        val saved=PlayerPresets().add("A",fields)
        assertTrue(runCatching { saved.add(" a ",fields) }.isFailure)
        val next=saved.remove(1).add("B",fields)
        assertEquals(2L,next.entries.single().id)
        assertTrue(runCatching { next.add("Empty",emptyList()) }.isFailure)
    }
    @Test fun editsDoNotChangePreviouslyAppliedValues() {
        val saved=PlayerPresets().add("Creature",fields)
        val original=saved.entries.single().applyTo(emptyList())
        val edited=saved.update(saved.entries.single().copy(properties=listOf(CreativeProperty("Health","30"))))
        assertEquals("12",original.first().value)
        assertEquals("30",edited.entries.single().properties.first().value)
    }
    @Test fun invalidRecordIsPreserved() {
        class Backend(var bytes:ByteArray?=null):RecordBackend {
            override fun read(maxBytes:Int)=bytes
            override fun replace(bytes:ByteArray) { this.bytes=bytes }
        }
        val backend=Backend()
        fun store()=LocalStore(backend,1,PlayerPresetsCodec,{PlayerPresets()},{true},262144)
        val saved=PlayerPresets().add("Creature",fields)
        assertEquals(WriteStatus.OK,store().write(saved))
        assertEquals(saved,store().read().value)
        val bad="invalid preset record".toByteArray()
        backend.bytes=bad
        assertEquals(WriteStatus.INVALID,store().read().status)
        assertEquals(WriteStatus.BLOCKED,store().write(saved))
        assertArrayEquals(bad,backend.bytes)
    }
}
