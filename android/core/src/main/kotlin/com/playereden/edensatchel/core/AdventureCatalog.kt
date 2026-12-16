package com.playereden.edensatchel.core

import java.util.Collections

/** Exact definition identity. A changed revision or changed content gets a different namespace. */
data class AdventureKey(val id:String,val revision:Int,val digest:String) {
    companion object {
        fun of(value:ValidatedAdventure)=AdventureKey(value.definition.id,value.definition.revision,AdventureIdentity.digest(value))
    }
}
data class AdventureCatalogEntry(val key:AdventureKey,val definition:ValidatedAdventure)
data class AdventureLocation(val key:AdventureKey,val slot:Int)
data class CatalogJourney(val location:AdventureLocation,val status:ReadStatus,val run:AdventureRun?)

/** Installed definitions only. Imported definition installation is a later transaction.
 * Backend mapping must be stable and injective across exact identities and slots.
 */
class AdventureCatalog(definitions:List<ValidatedAdventure>,backendFor:(AdventureKey,Int)->RecordBackend) {
    private val catalog:Map<AdventureKey,ValidatedAdventure>
    private val libraries:Map<AdventureKey,AdventureLibrary>
    init {
        require(definitions.size in 1..32)
        val pairs=definitions.map { AdventureKey.of(it) to it }
        require(pairs.map { it.first }.distinct().size==pairs.size)
        // One revision number cannot silently designate two different contents.
        require(pairs.map { it.first.id to it.first.revision }.distinct().size==pairs.size)
        catalog=Collections.unmodifiableMap(LinkedHashMap(pairs.toMap()))
        libraries=catalog.mapValues { (key,definition) ->
            AdventureLibrary(definition) { slot -> backendFor(key,slot) }
        }
    }
    fun definitions():List<AdventureCatalogEntry> = Collections.unmodifiableList(catalog.map { AdventureCatalogEntry(it.key,it.value) })
    fun definition(key:AdventureKey):ValidatedAdventure?=catalog[key]
    @Synchronized fun journeys():List<CatalogJourney> = libraries.flatMap { (key,library) ->
        library.entries().map { CatalogJourney(AdventureLocation(key,it.slot),it.status,it.run) }
    }
    @Synchronized fun begin(key:AdventureKey,id:String):Pair<AdventureLocation?,AdventureCommit> {
        val library=libraries[key] ?: return null to AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        val (slot,result)=library.begin(id)
        return slot?.let { AdventureLocation(key,it) } to result
    }
    @Synchronized fun read(location:AdventureLocation):ReadResult<AdventureRun?> {
        val library=libraries[location.key]
        if(library==null||location.slot !in 0 until AdventureLibrary.SLOT_COUNT) return ReadResult(ReadStatus.UNAVAILABLE,null)
        return library.read(location.slot)
    }
    @Synchronized fun apply(location:AdventureLocation,runId:String,action:AdventureAction):AdventureCommit {
        val library=libraries[location.key]
        if(library==null||location.slot !in 0 until AdventureLibrary.SLOT_COUNT) return AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        return library.apply(location.slot,runId,action)
    }
}
