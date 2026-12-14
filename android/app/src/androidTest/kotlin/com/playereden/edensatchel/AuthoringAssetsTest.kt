package com.playereden.edensatchel

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import com.playereden.edensatchel.core.AdventureImport

class AuthoringAssetsTest {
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
