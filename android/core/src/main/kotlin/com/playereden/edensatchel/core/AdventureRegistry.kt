package com.playereden.edensatchel.core

import java.util.Base64
import java.util.Collections

enum class InstallStatus { INSTALLED, EXISTING, CONFLICT, FULL, INVALID, BLOCKED, UNCERTAIN }
data class InstallResult(val status:InstallStatus,val key:AdventureKey?=null)
class AdventurePreview internal constructor(val definition:ValidatedAdventure) {
    val key=AdventureKey.of(definition)
    internal fun bytes()=AdventureExport.encode(definition)
}
data class PreviewResult(val preview:AdventurePreview?,val diagnostics:List<AdventureDiagnostic>)

/** Single atomic registry, no deletion or replacement of installed definitions.
 * One owner on the serial storage queue. A corrupt registry blocks installation.
 */
class AdventureRegistry(backend:RecordBackend,builtIns:List<ValidatedAdventure>) {
    companion object {
        const val MAX_INSTALLED=16
        const val MAX_RECORD_BYTES=1048576
    }
    private val builtInKeys=builtIns.map(AdventureKey::of)
    init {
        require(builtInKeys.size<=16)
        require(builtInKeys.map { it.id to it.revision }.distinct().size==builtInKeys.size)
    }
    private fun valid(values:List<ValidatedAdventure>):Boolean {
        val keys=builtInKeys+values.map(AdventureKey::of)
        return values.size<=MAX_INSTALLED&&keys.map { it.id to it.revision }.distinct().size==keys.size
    }
    private val codec=object:ValueCodec<List<ValidatedAdventure>> {
        override fun encode(value:List<ValidatedAdventure>):String {
            require(valid(value))
            return value.joinToString("\n") { Base64.getEncoder().encodeToString(AdventureExport.encode(it)) }
        }
        override fun decode(text:String):List<ValidatedAdventure> {
            if(text.isEmpty())return emptyList()
            val rows=text.split('\n')
            require(rows.size<=MAX_INSTALLED)
            val values=rows.map { row ->
                val bytes=Base64.getDecoder().decode(row)
                val d=AdventureImport.validate(bytes).definition?:error("Invalid definition")
                require(AdventureExport.encode(d).contentEquals(bytes))
                require(Base64.getEncoder().encodeToString(bytes)==row)
                d
            }
            require(valid(values))
            return Collections.unmodifiableList(values)
        }
    }
    private val store=LocalStore(backend,1,codec,{emptyList()},::valid,MAX_RECORD_BYTES)
    fun preview(bytes:ByteArray):PreviewResult {
        val result=AdventureImport.validate(bytes)
        return PreviewResult(result.definition?.let { AdventurePreview(it) },result.diagnostics)
    }
    @Synchronized fun read():ReadResult<List<ValidatedAdventure>> = store.read()
    @Synchronized fun install(preview:AdventurePreview):InstallResult {
        val key=preview.key
        val before=store.read()
        if(before.status !in setOf(ReadStatus.EMPTY,ReadStatus.OK))return InstallResult(InstallStatus.BLOCKED)
        val keys=builtInKeys+before.value.map(AdventureKey::of)
        val prior=keys.firstOrNull { it.id==key.id&&it.revision==key.revision }
        if(prior!=null)return InstallResult(if(prior==key)InstallStatus.EXISTING else InstallStatus.CONFLICT,prior)
        if(before.value.size>=MAX_INSTALLED)return InstallResult(InstallStatus.FULL)
        val next=before.value+preview.definition
        val encoded=try { codec.encode(next) }catch(_:Exception){return InstallResult(InstallStatus.INVALID)}
        if(("eden-local\n1\n"+encoded).toByteArray(Charsets.UTF_8).size>MAX_RECORD_BYTES)
            return InstallResult(InstallStatus.FULL)
        val result=store.write(next)
        val after=store.read()
        if(after.status==ReadStatus.OK&&runCatching { codec.encode(after.value)==encoded }.getOrDefault(false))
            return InstallResult(InstallStatus.INSTALLED,key)
        return InstallResult(if(result==WriteStatus.BLOCKED)InstallStatus.BLOCKED else InstallStatus.UNCERTAIN)
    }
}
