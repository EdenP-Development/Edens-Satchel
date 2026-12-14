package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureRegistryTest {
    private class Backend:RecordBackend {
        var bytes:ByteArray?=null
        var failure=0
        override fun read(maxBytes:Int)=bytes?.copyOf()
        override fun replace(bytes:ByteArray) {
            if(failure==1)throw java.io.IOException()
            this.bytes=bytes.copyOf()
            if(failure==2)throw java.io.IOException()
        }
    }
    private fun definition(id:String="story",revision:Int=1,title:String="Story")=ValidatedAdventure.validate(
        AdventureDefinition(id,revision,title,"end",emptyList(),emptyList(),listOf(
            AdventureScene("end","End","Done.",true)))).definition!!
    private val backend=Backend()
    private fun registry()=AdventureRegistry(backend,listOf(definition("builtin")))
    private fun preview(r:AdventureRegistry,d:ValidatedAdventure=definition())=r.preview(AdventureExport.encode(d)).preview!!
    @Test fun previewDoesNotWriteAndInstallSurvivesReopen() {
        val r=registry();val p=preview(r)
        assertNull(backend.bytes)
        assertEquals(InstallStatus.INSTALLED,r.install(p).status)
        val before=backend.bytes!!.copyOf()
        val fresh=registry()
        assertEquals(p.key,AdventureKey.of(fresh.read().value.single()))
        assertArrayEquals(before,backend.bytes)
    }
    @Test fun duplicateConflictAndNewRevision() {
        val r=registry();val p=preview(r)
        r.install(p);val before=backend.bytes!!.copyOf()
        assertEquals(InstallStatus.EXISTING,r.install(p).status)
        assertEquals(InstallStatus.CONFLICT,r.install(preview(r,definition(title="Changed"))).status)
        assertArrayEquals(before,backend.bytes)
        assertEquals(InstallStatus.INSTALLED,r.install(preview(r,definition(revision=2))).status)
        assertEquals(2,r.read().value.size)
    }
    @Test fun builtInIdentityProtected() {
        val r=registry()
        assertEquals(InstallStatus.EXISTING,r.install(preview(r,definition("builtin"))).status)
        assertEquals(InstallStatus.CONFLICT,r.install(preview(r,definition("builtin",title="Other"))).status)
        assertNull(backend.bytes)
    }
    @Test fun corruptAndFutureRegistryProtected() {
        val r=registry();val p=preview(r)
        for(text in listOf("bad","eden-local\n2\n")) {
            backend.bytes=text.toByteArray()
            assertEquals(InstallStatus.BLOCKED,r.install(p).status)
            assertArrayEquals(text.toByteArray(),backend.bytes)
        }
    }
    @Test fun failedWriteAndAmbiguousSuccess() {
        val r=registry();val p=preview(r)
        backend.failure=1
        assertEquals(InstallStatus.UNCERTAIN,r.install(p).status)
        assertNull(backend.bytes)
        backend.failure=2
        assertEquals(InstallStatus.INSTALLED,r.install(p).status)
        assertEquals(p.key,AdventureKey.of(registry().read().value.single()))
    }
    @Test fun fullRegistryNeverOverwrites() {
        val r=registry()
        repeat(AdventureRegistry.MAX_INSTALLED) { assertEquals(InstallStatus.INSTALLED,r.install(preview(r,definition("story-$it"))).status) }
        val before=backend.bytes!!.copyOf()
        assertEquals(InstallStatus.FULL,r.install(preview(r,definition("extra"))).status)
        assertArrayEquals(before,backend.bytes)
    }
}
