package com.playereden.edensatchel.core

/**
 * Fixed independent slots for the first adventure library. Slot zero is the
 * original preview record; callers supply a stable backend for each slot.
 * No index file, migration, deletion or implicit replacement is needed.
 * Construct exactly one owner per library on the process-wide I/O queue.
 */
class AdventureLibrary(adventure:ValidatedAdventure,backendFor:(Int)->RecordBackend) {
    companion object { const val SLOT_COUNT=8 }
    private val slots=List(SLOT_COUNT) { AdventureRunStore(backendFor(it),adventure) }
    data class Entry(val slot:Int,val status:ReadStatus,val run:AdventureRun?)
    @Synchronized fun entries():List<Entry> = slots.mapIndexed { index,store ->
        val result=store.read()
        Entry(index,result.status,result.value)
    }
    @Synchronized fun read(slot:Int):ReadResult<AdventureRun?> = slots[slot].read()
    @Synchronized fun begin(id:String):Pair<Int?,AdventureCommit> {
        val current=entries()
        // Never use an occupied, corrupt, unsupported or unreadable slot.
        val existing=current.firstOrNull { it.run?.id==id }
        if(existing!=null) return existing.slot to AdventureCommit(AdventureCommitStatus.EXISTING,existing.run)
        val free=current.firstOrNull { it.status==ReadStatus.EMPTY }
            ?: return null to AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        val result=slots[free.slot].start(id)
        // Only report a usable slot if its identity actually matches.
        return if(result.run?.id==id) free.slot to result else null to result
    }
    @Synchronized fun apply(slot:Int,runId:String,action:AdventureAction):AdventureCommit {
        val current=slots[slot].read()
        if(current.status!=ReadStatus.OK||current.value?.id!=runId)
            return AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        return slots[slot].apply(action)
    }
}
