package com.playereden.edensatchel.core

import org.junit.Assert.*
import org.junit.Test

class AdventureImportTest {
    private val valid="""{"format":1,"id":"test","revision":1,"title":"A journey","entry":"start","items":[{"id":"coin","title":"Coin"}],"flags":["helped"],"scenes":[{"id":"start","title":"Start","narrative":"Choose.","ending":false,"choices":[{"id":"go","label":"Go","target":"end","conditions":[],"effects":[{"type":"adjustItem","itemId":"coin","delta":1},{"type":"setFlag","flagId":"helped","value":true}]}]},{"id":"end","title":"End","narrative":"Done.","ending":true,"choices":[]}]}"""
    private fun parse(s:String)=AdventureImport.validate(s.toByteArray())
    private fun rejects(s:String,code:String) {
        val r=parse(s);assertNull(r.definition);assertTrue(r.diagnostics.any { it.code==code })
    }
    @Test fun importsAndExecutesTypedEffects() {
        val d=parse(valid).definition!!
        val e=AdventureEngine(d)
        val r=e.apply(e.start("one"),AdventureAction("a",0,"start","go"))
        assertEquals(AdventureOutcome.APPLIED,r.outcome)
        assertEquals(1,r.run.inventory["coin"]);assertEquals(true,r.run.flags["helped"])
    }
    @Test fun rejectsDuplicateAndUnknownFields() {
        rejects(valid.replace("\"format\":1","\"format\":1,\"format\":1"),"E_JSON_DUPLICATE")
        rejects(valid.replace("\"format\":1","\"format\":1,\"script\":\"evil\""),"E_IMPORT_FIELD")
    }
    @Test fun rejectsUnknownOperationsAndMissingReferences() {
        rejects(valid.replace("adjustItem","execute"),"E_IMPORT_OPERATION")
        rejects(valid.replace("\"target\":\"end\"","\"target\":\"missing\""),"E_REF")
    }
    @Test fun rejectsWrongTypesAndVersion() {
        rejects(valid.replace("\"delta\":1","\"delta\":\"1\""),"E_IMPORT_TYPE")
        rejects(valid.replace("\"format\":1","\"format\":2"),"E_FORMAT")
        rejects(valid.replace("\"delta\":1","\"delta\":1.5"),"E_JSON")
    }
    @Test fun rejectsSizeDepthAndMalformedUtf8() {
        assertEquals("E_IMPORT_SIZE",AdventureImport.validate(ByteArray(AdventureImport.MAX_BYTES+1)).diagnostics.single().code)
        rejects("[".repeat(20)+"0"+"]".repeat(20),"E_JSON_LIMIT")
        assertEquals("E_IMPORT_UTF8",AdventureImport.validate(byteArrayOf(0xc3.toByte(),0x28)).diagnostics.single().code)
    }
    @Test fun unicodeAndTrailingInput() {
        assertNotNull(parse(valid.replace("A journey","A \uD83D\uDE00 journey")).definition)
        rejects(valid.replace("A journey","\\uD800"),"E_JSON_UNICODE")
        rejects(valid+"{}","E_JSON")
        rejects(valid.replace("\"title\":\"A journey\",",""),"E_IMPORT_REQUIRED")
    }
}
