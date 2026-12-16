package com.playereden.edensatchel.core
import org.junit.Assert.*
import org.junit.Test

class PreferencesTest {
    @Test fun roundTrip() {
        for (value in listOf(Preferences(), Preferences(true))) {
            assertEquals(value, PreferencesCodec.decode(PreferencesCodec.encode(value)))
        }
    }
    @Test fun feedbackPreferencesAndLegacyCompatibility() {
        for (motion in listOf(false,true)) for (sound in listOf(false,true)) for (tactile in listOf(false,true)) {
            val p=Preferences(motion,sound,tactile)
            assertEquals(p,PreferencesCodec.decode(PreferencesCodec.encode(p)))
        }
        assertEquals(Preferences(true,true,true),PreferencesCodec.decode("true"))
        assertEquals(Preferences(false,true,true),PreferencesCodec.decode("false"))
        assertTrue(runCatching { PreferencesCodec.decode("true,false") }.isFailure)
        assertTrue(runCatching { PreferencesCodec.decode("true,false,maybe") }.isFailure)
    }
    @Test fun strictDecode() {
        for (value in listOf("", "TRUE", " true", "1", "false\n")) {
            try { PreferencesCodec.decode(value); fail("Accepted invalid preference") }
            catch (_: IllegalArgumentException) {}
        }
    }
    @Test fun systemAndUserMotionPolicy() {
        assertTrue(motionAllowed(Preferences(false), true))
        assertFalse(motionAllowed(Preferences(true), true))
        assertFalse(motionAllowed(Preferences(false), false))
        assertFalse(motionAllowed(Preferences(true), false))
    }
    @Test fun independentPreferenceStorage() {
        val backend = object : RecordBackend {
            var bytes: ByteArray? = null
            override fun read(maxBytes: Int) = bytes?.copyOf()
            override fun replace(bytes: ByteArray) { this.bytes = bytes.copyOf() }
        }
        val store = LocalStore(backend, 1, PreferencesCodec, { Preferences() }, { true })
        assertEquals(ReadStatus.EMPTY, store.read().status)
        assertEquals(WriteStatus.OK, store.write(Preferences(true)))
        assertEquals(ReadResult(ReadStatus.OK, Preferences(true)), store.read())
        backend.bytes = "eden-local\n1\nwrong".toByteArray()
        assertEquals(WriteStatus.BLOCKED, store.write(Preferences()))
        assertArrayEquals("eden-local\n1\nwrong".toByteArray(), backend.bytes)
    }
}
