package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class CreativeCollectionTest {
    private val image=CreativeImageRef("a".repeat(64))
    @Test fun metadataAndUnicodeRoundtrip() {
        val collection=CreativeCollection().add("Åsa 🐉",CreativeKind.CREATURE,"Painted\nminiature",image).add("Lantern",CreativeKind.PROP)
        assertEquals(collection,CreativeCollectionCodec.decode(CreativeCollectionCodec.encode(collection)))
        assertEquals(CreativeCollection(),CreativeCollectionCodec.decode("1"))
    }
    @Test fun reusableReferencesAndStableIdentity() {
        val collection=CreativeCollection().add("A",image=image).add("B",image=image)
        assertEquals(setOf(image),collection.imageReferences())
        val removed=collection.remove(1).add("C")
        assertEquals(listOf(2L,3L),removed.entries.map { it.id })
        assertEquals(setOf(image),removed.imageReferences())
        assertEquals(emptySet<CreativeImageRef>(),removed.remove(2).imageReferences())
    }
    @Test fun editsKeepOtherEntries() {
        val collection=CreativeCollection().add("A").add("B")
        val updated=collection.update(collection.entries.first().copy(kind=CreativeKind.TOKEN,image=image))
        assertEquals(collection.entries[1],updated.entries[1])
        assertEquals(image,updated.entries.first().image)
        assertTrue(runCatching { updated.remove(999) }.isFailure)
    }
    @Test fun rejectsInvalidReferencesAndRecords() {
        assertTrue(runCatching { CreativeImageRef("../image.png") }.isFailure)
        assertTrue(runCatching { CreativeImageRef("A".repeat(64)) }.isFailure)
        assertTrue(runCatching { CreativeCollection().add(" ") }.isFailure)
        assertTrue(runCatching { CreativeCollection().add("\uD800") }.isFailure)
        assertTrue(runCatching { CreativeCollectionCodec.decode("2\n1:UNKNOWN:QQ==::") }.isFailure)
        assertTrue(runCatching { CreativeCollectionCodec.decode("2\n1:OTHER:/w==::") }.isFailure)
    }
    @Test fun localStoreAndInvalidProtection() {
        class Backend(var bytes:ByteArray?=null):RecordBackend {
            override fun read(maxBytes:Int)=bytes
            override fun replace(bytes:ByteArray) { this.bytes=bytes }
        }
        val backend=Backend()
        fun store()=LocalStore(backend,1,CreativeCollectionCodec,{CreativeCollection()},{true},524288)
        val collection=CreativeCollection().add("Marker",CreativeKind.TOKEN,image=image)
        assertEquals(WriteStatus.OK,store().write(collection))
        assertEquals(collection,store().read().value)
        val invalid="bad creative collection".toByteArray()
        backend.bytes=invalid
        assertEquals(ReadStatus.INVALID,store().read().status)
        assertEquals(WriteStatus.BLOCKED,store().write(collection))
        assertArrayEquals(invalid,backend.bytes)
    }
}
