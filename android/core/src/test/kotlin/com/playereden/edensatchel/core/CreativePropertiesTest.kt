package com.playereden.edensatchel.core

import org.junit.Test
import org.junit.Assert.*

class CreativePropertiesTest {
    @Test fun readsLegacyMetadataWithoutProperties() {
        val legacy=CreativeCollectionCodec.decode("2\n1:PROP:TGFudGVybg==::")
        assertEquals("Lantern",legacy.entries.single().name)
        assertTrue(legacy.entries.single().properties.isEmpty())
        assertEquals(legacy,CreativeCollectionCodec.decode(CreativeCollectionCodec.encode(legacy)))
    }
    @Test fun presetDoesNotOverwriteAndValuesRemainOptional() {
        val existing=listOf(CreativeProperty(" damage ","2d6"),CreativeProperty("My rule","Optional"))
        val fields=CreativePreset.WEAPON.applyTo(existing)
        assertEquals(existing,fields.take(2))
        assertEquals(listOf("Range","Durability","Weight"),fields.drop(2).map { it.label })
        assertTrue(fields.drop(2).all { it.value.isEmpty() })
        assertEquals(fields,CreativePreset.WEAPON.applyTo(fields))
    }
    @Test fun roundtripCustomPropertiesAndImage() {
        val image=CreativeImageRef("a".repeat(64))
        val collection=CreativeCollection().add("Blade",CreativeKind.PROP,"Note",image,
            listOf(CreativeProperty("Damage","1d8"),CreativeProperty("Luck","Åsa 🐉")))
        assertEquals(collection,CreativeCollectionCodec.decode(CreativeCollectionCodec.encode(collection)))
    }
    @Test fun rejectDuplicatesAndBoundPresets() {
        assertTrue(runCatching { CreativeCollection().add("A",properties=listOf(CreativeProperty("HP"),CreativeProperty(" hp "))) }.isFailure)
        val full=(1..12).map { CreativeProperty("Custom "+it) }
        assertEquals(full,CreativePreset.CREATURE.applyTo(full))
        assertTrue(runCatching { CreativeCollection().add("A",properties=full+CreativeProperty("Extra")) }.isFailure)
    }
}
