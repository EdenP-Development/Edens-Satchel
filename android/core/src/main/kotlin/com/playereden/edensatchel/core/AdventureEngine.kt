package com.playereden.edensatchel.core

import java.util.Collections
import java.security.MessageDigest
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

data class AdventureAction(val id:String,val expectedRevision:Long,val sceneId:String,val choiceId:String)
data class AdventureReceipt(val action:AdventureAction,val target:String,val revision:Long)
enum class AdventureOutcome { APPLIED, DUPLICATE, CONFLICT, STALE, WRONG_DEFINITION, INVALID_ACTION, UNAVAILABLE, EFFECT_LIMIT }
data class AdventureTransition(val outcome:AdventureOutcome,val run:AdventureRun,val receipt:AdventureReceipt?=null)

private fun <K,V> immutableMap(input:Map<K,V>):Map<K,V> = Collections.unmodifiableMap(LinkedHashMap(input))
private fun <T> immutableList(input:List<T>):List<T> = Collections.unmodifiableList(ArrayList(input))

/** Canonical v1 encoding for identity, not a portable import format. Length-prefixed UTF-8, ordered lists. */
object AdventureIdentity {
    fun digest(adventure:ValidatedAdventure):String {
        val d=adventure.definition
        val bytes=ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            fun str(s:String) { val b=s.toByteArray(Charsets.UTF_8);out.writeInt(b.size);out.write(b) }
            str("eden-adventure-identity-v1")
            out.writeInt(d.format);str(d.id);out.writeInt(d.revision);str(d.title);str(d.entry)
            out.writeInt(d.items.size);d.items.forEach { str(it.id);str(it.title) }
            out.writeInt(d.flags.size);d.flags.forEach { str(it) }
            out.writeInt(d.scenes.size);d.scenes.forEach { scene ->
                str(scene.id);str(scene.title);str(scene.narrative);out.writeBoolean(scene.ending)
                out.writeInt(scene.choices.size);scene.choices.forEach { choice ->
                    str(choice.id);str(choice.label);str(choice.target)
                    out.writeInt(choice.conditions.size);choice.conditions.forEach {
                        when(it) {
                            is AdventureCondition.HasItem -> { out.writeByte(1);str(it.itemId);out.writeInt(it.minimum) }
                            is AdventureCondition.FlagEquals -> { out.writeByte(2);str(it.flagId);out.writeBoolean(it.value) }
                        }
                    }
                    out.writeInt(choice.effects.size);choice.effects.forEach {
                        when(it) {
                            is AdventureEffect.AdjustItem -> { out.writeByte(1);str(it.itemId);out.writeInt(it.delta) }
                            is AdventureEffect.SetFlag -> { out.writeByte(2);str(it.flagId);out.writeBoolean(it.value) }
                        }
                    }
                }
            }
        }
        return MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
}

/** Immutable in-memory run. Durable storage/decoding is a separate gate. */
class AdventureRun internal constructor(
    val id:String,val definitionId:String,val definitionRevision:Int,val digest:String,
    val sceneId:String,val revision:Long,inventory:Map<String,Int>,flags:Map<String,Boolean>,receipts:List<AdventureReceipt>
) {
    val inventory=immutableMap(inventory)
    val flags=immutableMap(flags)
    val receipts=immutableList(receipts)
}

class AdventureEngine(private val adventure:ValidatedAdventure) {
    companion object { const val RECEIPT_LIMIT=64 }
    private val d=adventure.definition
    private val digest=AdventureIdentity.digest(adventure)
    private val scenes=d.scenes.associateBy { it.id }
    private val validId=Regex("[a-z0-9_-]{1,64}")
    fun start(id:String):AdventureRun {
        require(id.matches(validId))
        return AdventureRun(id,d.id,d.revision,digest,d.entry,0,emptyMap(),emptyMap(),emptyList())
    }
    private fun matches(run:AdventureRun)=run.definitionId==d.id&&run.definitionRevision==d.revision&&run.digest==digest
    private fun eligible(run:AdventureRun,choice:AdventureChoice)=choice.conditions.all {
        when(it) {
            is AdventureCondition.HasItem -> (run.inventory[it.itemId]?:0)>=it.minimum
            is AdventureCondition.FlagEquals -> (run.flags[it.flagId]?:false)==it.value
        }
    }
    fun choices(run:AdventureRun):List<AdventureChoice> {
        require(matches(run))
        return immutableList(scenes.getValue(run.sceneId).choices.filter { eligible(run,it) })
    }
    fun apply(run:AdventureRun,action:AdventureAction):AdventureTransition {
        fun reject(outcome:AdventureOutcome)=AdventureTransition(outcome,run)
        if(!matches(run)) return reject(AdventureOutcome.WRONG_DEFINITION)
        if(!action.id.matches(validId)||action.expectedRevision<0) return reject(AdventureOutcome.INVALID_ACTION)
        val prior=run.receipts.find { it.action.id==action.id }
        if(prior!=null) return if(prior.action==action) AdventureTransition(AdventureOutcome.DUPLICATE,run,prior) else reject(AdventureOutcome.CONFLICT)
        if(action.expectedRevision!=run.revision||action.sceneId!=run.sceneId) return reject(AdventureOutcome.STALE)
        if(run.revision==Long.MAX_VALUE) return reject(AdventureOutcome.EFFECT_LIMIT)
        val choice=scenes[run.sceneId]?.choices?.find { it.id==action.choiceId } ?: return reject(AdventureOutcome.UNAVAILABLE)
        if(!eligible(run,choice)) return reject(AdventureOutcome.UNAVAILABLE)
        val inventory=run.inventory.toMutableMap()
        val flags=run.flags.toMutableMap()
        for(effect in choice.effects) {
            when(effect) {
                is AdventureEffect.AdjustItem -> {
                    val value=(inventory[effect.itemId]?:0).toLong()+effect.delta
                    if(value !in 0L..9999L) return reject(AdventureOutcome.EFFECT_LIMIT)
                    if(value==0L) inventory.remove(effect.itemId) else inventory[effect.itemId]=value.toInt()
                }
                is AdventureEffect.SetFlag -> flags[effect.flagId]=effect.value
            }
        }
        val receipt=AdventureReceipt(action,choice.target,run.revision+1)
        val next=AdventureRun(run.id,d.id,d.revision,digest,choice.target,receipt.revision,inventory,flags,(run.receipts+receipt).takeLast(RECEIPT_LIMIT))
        return AdventureTransition(AdventureOutcome.APPLIED,next,receipt)
    }
}
