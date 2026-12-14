package com.playereden.edensatchel.core

/** Versioned local payload; only the pinned definition can decode its run. */
class AdventureRunCodec(private val adventure:ValidatedAdventure):ValueCodec<AdventureRun?> {
    private val d=adventure.definition
    private val digest=AdventureIdentity.digest(adventure)
    private val ids=Regex("[a-z0-9_-]{1,64}")
    private val scenes=d.scenes.associateBy { it.id }
    private val itemIds=d.items.map { it.id }.toSet()
    private fun valid(run:AdventureRun):Boolean {
        if(!run.id.matches(ids)||run.definitionId!=d.id||run.definitionRevision!=d.revision||
            run.digest!=digest||run.sceneId !in scenes||run.revision<0) return false
        if(run.inventory.any { it.key !in itemIds||it.value !in 1..9999 }||
            run.flags.keys.any { it !in d.flags }) return false
        if(run.receipts.size!=minOf(run.revision,AdventureEngine.RECEIPT_LIMIT.toLong()).toInt()||
            run.receipts.map { it.action.id }.distinct().size!=run.receipts.size) return false
        if(run.revision==0L) return run.sceneId==d.entry&&run.inventory.isEmpty()&&run.flags.isEmpty()
        var previous:String?=if(run.revision<=AdventureEngine.RECEIPT_LIMIT) d.entry else null
        for((i,r) in run.receipts.withIndex()) {
            val a=r.action
            val revision=run.revision-run.receipts.size+i+1
            if(!a.id.matches(ids)||r.revision!=revision||a.expectedRevision!=revision-1||
                (previous!=null&&a.sceneId!=previous)) return false
            val choice=scenes[a.sceneId]?.choices?.find { it.id==a.choiceId } ?: return false
            if(choice.target!=r.target) return false
            previous=r.target
        }
        return previous==run.sceneId
    }
    override fun encode(value:AdventureRun?):String {
        require(value!=null&&valid(value))
        return listOf("adventure-run-v1",value.id,value.definitionId,value.definitionRevision.toString(),
            value.digest,value.sceneId,value.revision.toString(),
            value.inventory.toSortedMap().entries.joinToString(",") { it.key+":"+it.value },
            value.flags.toSortedMap().entries.joinToString(",") { it.key+":"+it.value },
            value.receipts.joinToString(",") { r ->
                listOf(r.action.id,r.action.expectedRevision,r.action.sceneId,r.action.choiceId,r.target,r.revision).joinToString(":")
            }).joinToString("\n")
    }
    override fun decode(text:String):AdventureRun {
        require(text.length<=65536)
        val lines=text.split("\n")
        require(lines.size==10&&lines[0]=="adventure-run-v1")
        fun <T> map(line:String,limit:Int,parse:(String)->T):Map<String,T> {
            if(line.isEmpty()) return emptyMap()
            val rows=line.split(",");require(rows.size<=limit)
            val result=linkedMapOf<String,T>()
            for(row in rows) {
                val parts=row.split(":");require(parts.size==2&&parts[0] !in result)
                result[parts[0]]=parse(parts[1])
            }
            return result
        }
        val inventory=map(lines[7],64) { it.toInt() }
        val flags=map(lines[8],64) { require(it=="true"||it=="false");it=="true" }
        val rows=if(lines[9].isEmpty()) emptyList() else lines[9].split(",")
        require(rows.size<=AdventureEngine.RECEIPT_LIMIT)
        val receipts=rows.map {
            val p=it.split(":");require(p.size==6)
            AdventureReceipt(AdventureAction(p[0],p[1].toLong(),p[2],p[3]),p[4],p[5].toLong())
        }
        val run=AdventureRun(lines[1],lines[2],lines[3].toInt(),lines[4],lines[5],lines[6].toLong(),inventory,flags,receipts)
        require(valid(run))
        require(encode(run)==text) { "Noncanonical run payload" }
        return run
    }
}
enum class AdventureCommitStatus { SAVED, EXISTING, REJECTED, BLOCKED, UNCERTAIN }
data class AdventureCommit(val status:AdventureCommitStatus,val run:AdventureRun?,val outcome:AdventureOutcome?=null)

/** One owner per slot, serialized read/resolve/write/readback. No optimistic publication. */
class AdventureRunStore(backend:RecordBackend,adventure:ValidatedAdventure) {
    private val codec=AdventureRunCodec(adventure)
    private val engine=AdventureEngine(adventure)
    private val store=LocalStore<AdventureRun?>(backend,1,codec,{null},{it!=null})
    @Synchronized fun read():ReadResult<AdventureRun?> = store.read()
    private fun persist(run:AdventureRun):AdventureCommit {
        val result=store.write(run)
        val after=store.read()
        if(after.status==ReadStatus.OK&&after.value!=null&&codec.encode(after.value)==codec.encode(run))
            return AdventureCommit(AdventureCommitStatus.SAVED,after.value)
        return AdventureCommit(if(result==WriteStatus.BLOCKED) AdventureCommitStatus.BLOCKED else AdventureCommitStatus.UNCERTAIN,null)
    }
    @Synchronized fun start(id:String):AdventureCommit {
        val before=store.read()
        return when(before.status) {
            ReadStatus.EMPTY -> persist(engine.start(id))
            ReadStatus.OK -> AdventureCommit(AdventureCommitStatus.EXISTING,before.value)
            else -> AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        }
    }
    @Synchronized fun apply(action:AdventureAction):AdventureCommit {
        val before=store.read()
        val run=before.value
        if(before.status!=ReadStatus.OK||run==null) return AdventureCommit(AdventureCommitStatus.BLOCKED,null)
        val transition=engine.apply(run,action)
        return when(transition.outcome) {
            AdventureOutcome.APPLIED -> persist(transition.run).let { it.copy(outcome=if(it.status==AdventureCommitStatus.SAVED) transition.outcome else null) }
            AdventureOutcome.DUPLICATE -> AdventureCommit(AdventureCommitStatus.EXISTING,run,transition.outcome)
            else -> AdventureCommit(AdventureCommitStatus.REJECTED,run,transition.outcome)
        }
    }
}
