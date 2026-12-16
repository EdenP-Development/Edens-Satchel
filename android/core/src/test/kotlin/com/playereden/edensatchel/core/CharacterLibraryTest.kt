package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class CharacterLibraryTest {
    @Test fun independentSheetsAndStableIds() {
        val library = CharacterLibrary().add("Rook").add("Rook")
        val edited = library.update(library.entries.first().copy(notes = "Camp\nJournal"))
        assertEquals(listOf(1L, 2L), edited.entries.map { it.id })
        assertEquals("", edited.entries[1].notes)
        assertEquals(3L, edited.nextId)
    }
    @Test fun freeformUnicodeRoundtrip() {
        val library = CharacterLibrary().add("Åsa 🐉")
        val edited = library.update(library.entries.first().copy(description = "Scout: healer", notes = "A\nB",
            attributes = listOf(CharacterAttribute("Health", "7/12"), CharacterAttribute("Oath", ""))))
        assertEquals(edited, CharacterLibraryCodec.decode(CharacterLibraryCodec.encode(edited)))
        assertEquals(CharacterLibrary(), CharacterLibraryCodec.decode("1"))
    }
    @Test fun invalidRecordsRejected() {
        assertTrue(runCatching { CharacterLibrary().add(" ") }.isFailure)
        assertTrue(runCatching { CharacterSheet(1, "\uD800") }.isFailure)
        assertTrue(runCatching { CharacterSheet(1, "A", attributes = listOf(CharacterAttribute("HP", "2"), CharacterAttribute("hp", "3"))) }.isFailure)
        assertTrue(runCatching { CharacterLibraryCodec.decode("2\n1:/w==::") }.isFailure)
        assertTrue(runCatching { CharacterLibraryCodec.decode("1\n1:QQ==::") }.isFailure)
        assertTrue(runCatching { CharacterLibrary().update(CharacterSheet(9, "Unknown")) }.isFailure)
    }
    @Test fun deletionDoesNotReuseIdentity() {
        val library=CharacterLibrary().add("A").add("B")
        val next=library.remove(1).add("C")
        assertEquals(listOf(2L,3L),next.entries.map { it.id })
        assertEquals(4L,next.nextId)
        assertEquals(next,CharacterLibraryCodec.decode(CharacterLibraryCodec.encode(next)))
        assertTrue(runCatching { next.remove(1) }.isFailure)
    }
    @Test fun storageRoundtripAndCorruptProtection() {
        class Backend(var bytes: ByteArray? = null) : RecordBackend {
            override fun read(maxBytes: Int) = bytes
            override fun replace(bytes: ByteArray) { this.bytes = bytes }
        }
        val backend = Backend()
        fun store() = LocalStore(backend, 1, CharacterLibraryCodec, { CharacterLibrary() }, { true }, 524288)
        val library = CharacterLibrary().add("Independent hero")
        assertEquals(WriteStatus.OK, store().write(library))
        assertEquals(library, store().read().value)
        val corrupt = "invalid".toByteArray()
        backend.bytes = corrupt
        assertEquals(ReadStatus.INVALID, store().read().status)
        assertEquals(WriteStatus.BLOCKED, store().write(library))
        assertArrayEquals(corrupt, backend.bytes)
    }
}
