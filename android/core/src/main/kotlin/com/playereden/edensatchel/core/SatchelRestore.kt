package com.playereden.edensatchel.core

enum class RestoreStatus { APPLIED, RECOVERED, NO_PENDING, BLOCKED, INVALID, RECOVERY_REQUIRED }

/**
 * All calls must execute on the same exclusive serial owner as normal tool reads/writes.
 * Startup must recover before exposing any tools. Journal replacement is atomic.
 * A pending journal always means roll back to the previous logical snapshot.
 */
class SatchelRestore(
    private val counters: LocalStore<CounterBoard>,
    private val history: LocalStore<List<RollResult>>,
    private val preferences: LocalStore<Preferences>,
    private val journal: RecordBackend
) {
    private val marker = "eden-restore-pending\n".toByteArray(Charsets.UTF_8)
    private val idle = "eden-restore-idle\n".toByteArray(Charsets.UTF_8)
    private val limit = SatchelBackup.MAX_BYTES + 64

    private fun snapshot(): SatchelSnapshot? {
        val c=counters.read()
        val h=history.read()
        val p=preferences.read()
        if(listOf(c.status,h.status,p.status).any { it !in setOf(ReadStatus.OK,ReadStatus.EMPTY) }) return null
        return SatchelSnapshot(c.value,h.value,p.value)
    }
    private fun replaceAll(value: SatchelSnapshot): Boolean {
        if(counters.write(value.counters)!=WriteStatus.OK) return false
        if(history.write(value.history)!=WriteStatus.OK) return false
        if(preferences.write(value.preferences)!=WriteStatus.OK) return false
        return snapshot()==value
    }
    private fun readJournal() = journal.read(limit)?.also { require(it.size<=limit) }
    private fun isIdle(bytes: ByteArray?) = bytes==null || bytes.contentEquals(idle)
    private fun settle(): Boolean = try {
        journal.replace(idle)
        readJournal()?.contentEquals(idle)==true
    } catch(_:Exception) { false }

    @Synchronized fun export(): ByteArray? = try {
        if(!isIdle(readJournal())) null else snapshot()?.let(SatchelBackup::encode)
    } catch(_:Exception) { null }

    @Synchronized fun recover(): RestoreStatus = try {
        val bytes=readJournal()
        if(isIdle(bytes)) RestoreStatus.NO_PENDING
        else {
            require(bytes!=null && bytes.size>marker.size && bytes.copyOfRange(0,marker.size).contentEquals(marker))
            val previous=SatchelBackup.decode(bytes.copyOfRange(marker.size,bytes.size))
            if(replaceAll(previous) && settle()) RestoreStatus.RECOVERED else RestoreStatus.RECOVERY_REQUIRED
        }
    } catch(_:Exception) { RestoreStatus.RECOVERY_REQUIRED }

    /** Caller must confirm the exact validated preview bytes, not re-read a mutable file. */
    @Synchronized fun restore(confirmedBytes: ByteArray): RestoreStatus {
        val target=try { SatchelBackup.decode(confirmedBytes.copyOf()) } catch(_:Exception) { return RestoreStatus.INVALID }
        try {
            if(!isIdle(readJournal())) return RestoreStatus.RECOVERY_REQUIRED
            val previous=snapshot() ?: return RestoreStatus.BLOCKED
            val pending=marker+SatchelBackup.encode(previous)
            journal.replace(pending)
            if(readJournal()?.contentEquals(pending)!=true) return RestoreStatus.RECOVERY_REQUIRED
            if(replaceAll(target) && settle()) return RestoreStatus.APPLIED
            return if(recover()==RestoreStatus.RECOVERED) RestoreStatus.RECOVERED else RestoreStatus.RECOVERY_REQUIRED
        } catch(_:Exception) { return RestoreStatus.RECOVERY_REQUIRED }
    }
}
