package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class WorkspaceTabletopSectionsTest {
    private fun data(): WorkspaceTabletopSnapshot {
        val sheet = CharacterSheet(5, "Élan", "Traveler", "Line 1\nLine 2",
            listOf(CharacterAttribute("Health", "12")))
        return WorkspaceTabletopSnapshot(
            legacyCounter = Counter(19),
            counters = CounterBoard().add("Torch", -1),
            history = listOf(RollResult(RollRequest(Die.D20, 2, -2), listOf(4, 17))),
            preferences = Preferences(true, false, false),
            characters = CharacterLibrary(9, listOf(sheet)),
            inventory = TableInventory().add("Rope", 0, "Gear", "50 ft\nUsed"),
            encounter = Encounter().add("Scout", 12).add("Guide", 11).begin().advance(),
            presets = PlayerPresets().add("Traveler", listOf(CreativeProperty("Speed", "6")))
        )
    }
    private fun encoded() = WorkspaceTabletopSections.encode(data())
    private fun rejects(input: Map<String, ByteArray>) {
        assertTrue(runCatching { WorkspaceTabletopSections.decode(input) }.isFailure)
    }

    @Test fun populatedRoundTripPreservesIdentityAndActiveTurn() {
        val value = data()
        val restored = WorkspaceTabletopSections.decode(WorkspaceTabletopSections.encode(value))
        assertEquals(value, restored)
        assertEquals(9L, restored.characters.nextId)
        assertEquals(2L, restored.encounter.activeId ?: -1L)
    }

    @Test fun emptySnapshotRoundTrip() {
        val value = WorkspaceTabletopSnapshot()
        assertEquals(value, WorkspaceTabletopSections.decode(WorkspaceTabletopSections.encode(value)))
        assertEquals(8, WorkspaceTabletopSections.names.size)
    }

    @Test fun deterministicCanonicalOutput() {
        val a = encoded()
        val b = WorkspaceTabletopSections.encode(WorkspaceTabletopSections.decode(a))
        assertEquals(a.keys,b.keys)
        a.forEach { (name, bytes) -> assertArrayEquals(bytes,b.getValue(name)) }
    }

    @Test fun missingSectionRejected() {
        for (name in WorkspaceTabletopSections.names) rejects(encoded() - name)
    }

    @Test fun unknownSectionRejected() {
        rejects(encoded() + ("creative-images" to byteArrayOf(1)))
        rejects(encoded() + ("../characters" to byteArrayOf(1)))
    }

    @Test fun overLimitRejectedBeforeDecode() {
        rejects(encoded() + ("inventory" to ByteArray(524288)))
        rejects(encoded() + ("roll-history" to ByteArray(8192)))
    }

    @Test fun malformedUtf8Rejected() {
        rejects(encoded() + ("characters" to byteArrayOf(0xc3.toByte(),0x28)))
    }

    @Test fun noncanonicalAndInvalidValueRejected() {
        rejects(encoded() + ("legacy-counter" to "019".toByteArray()))
        rejects(encoded() + ("legacy-counter" to "-1".toByteArray()))
        rejects(encoded() + ("encounter" to "2:1:1".toByteArray()))
    }

    @Test fun outputAndDecodedSnapshotDoNotAliasInputBytes() {
        val a = encoded()
        val decoded = WorkspaceTabletopSections.decode(a)
        a.values.forEach { it.fill(0) }
        assertEquals(data(), decoded)
        assertEquals(data(), WorkspaceTabletopSections.decode(WorkspaceTabletopSections.encode(decoded)))
    }
}
