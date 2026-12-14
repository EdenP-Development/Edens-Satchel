package com.playereden.edensatchel

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import com.playereden.edensatchel.core.AdventureImport

class AuthoringAssetsTest {
    @Test fun completeBundleContainsExactResourcesOnly() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val bytes=AuthoringKit.bundle(context)
        val text=bytes.toString(Charsets.UTF_8)
        assertArrayEquals(bytes,AuthoringKit.bundle(context))
        AuthoringKit.files.values.forEach { path ->
            val expected="===== BEGIN "+path+" =====\n"+AuthoringKit.read(context,path)+"\n===== END "+path+" ====="
            assertTrue(path,text.contains(expected))
        }
        assertEquals(7,Regex("===== BEGIN ").findAll(text).count())
        assertTrue(bytes.size<=262144)
    }
    @Test fun packagedResourcesReadableAndExamplesValid() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(7,AuthoringKit.files.size)
        AuthoringKit.files.values.forEach { path ->
            val text=AuthoringKit.read(context,path)
            assertTrue(path,text.isNotBlank())
            if(path.startsWith("examples/")) assertNotNull(path,AdventureImport.validate(text.toByteArray(Charsets.UTF_8)).definition)
        }
    }
}
