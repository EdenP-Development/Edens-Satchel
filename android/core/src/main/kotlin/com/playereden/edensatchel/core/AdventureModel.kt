package com.playereden.edensatchel.core

import java.util.Collections

sealed interface AdventureCondition {
    data class HasItem(val itemId: String,val minimum: Int): AdventureCondition
    data class FlagEquals(val flagId: String,val value: Boolean): AdventureCondition
}
sealed interface AdventureEffect {
    data class AdjustItem(val itemId: String,val delta: Int): AdventureEffect
    data class SetFlag(val flagId: String,val value: Boolean): AdventureEffect
}
data class AdventureItem(val id: String,val title: String)
data class AdventureChoice(val id: String,val label: String,val target: String,
    val conditions: List<AdventureCondition> = emptyList(),val effects: List<AdventureEffect> = emptyList())
data class AdventureScene(val id: String,val title: String,val narrative: String,
    val ending: Boolean,val choices: List<AdventureChoice> = emptyList())
data class AdventureDefinition(val id: String,val revision: Int,val title: String,val entry: String,
    val items: List<AdventureItem>,val flags: List<String>,val scenes: List<AdventureScene>,val format: Int=1)
data class AdventureDiagnostic(val code: String,val path: String,val warning: Boolean=false)
data class AdventureValidation(val definition: ValidatedAdventure?,val diagnostics: List<AdventureDiagnostic>)

private fun <T> frozen(values: List<T>): List<T> = Collections.unmodifiableList(ArrayList(values))

/** Only structurally validated content enters the engine. All nested lists are defensively copied. */
class ValidatedAdventure private constructor(val definition: AdventureDefinition) {
    companion object {
        fun validate(input: AdventureDefinition): AdventureValidation {
            val diagnostics=mutableListOf<AdventureDiagnostic>()
            fun error(code:String,path:String) { diagnostics.add(AdventureDiagnostic(code,path)) }
            fun warn(code:String,path:String) { diagnostics.add(AdventureDiagnostic(code,path,true)) }
            fun id(value:String,path:String) { if(!value.matches(Regex("[a-z0-9_-]{1,64}"))) error("E_ID",path) }
            fun text(value:String,max:Int,path:String) {
                if(!Charsets.UTF_8.newEncoder().canEncode(value)||value.isBlank()||value.length>max||value.any { it.isISOControl() && it!='\n' && it!='\t' }) error("E_TEXT",path)
            }
            if(input.format!=1) error("E_FORMAT","/format")
            if(input.revision<=0) error("E_REVISION","/revision")
            id(input.id,"/id");id(input.entry,"/entry");text(input.title,120,"/title")
            if(input.items.size>64||input.flags.size>64||input.scenes.size !in 1..128) {
                error("E_LIMIT","/")
                return AdventureValidation(null,frozen(diagnostics))
            }
            val itemIds=mutableSetOf<String>()
            val flagIds=mutableSetOf<String>()
            val sceneIds=mutableSetOf<String>()
            input.items.forEachIndexed { i,item ->
                id(item.id,"/items/$i/id");text(item.title,120,"/items/$i/title")
                if(!itemIds.add(item.id)) error("E_DUPLICATE","/items/$i/id")
            }
            input.flags.forEachIndexed { i,flag ->
                id(flag,"/flags/$i")
                if(!flagIds.add(flag)) error("E_DUPLICATE","/flags/$i")
            }
            input.scenes.forEachIndexed { i,scene ->
                id(scene.id,"/scenes/$i/id")
                if(!sceneIds.add(scene.id)) error("E_DUPLICATE","/scenes/$i/id")
            }
            if(input.entry !in sceneIds) error("E_REF","/entry")
            input.scenes.forEachIndexed { i,scene ->
                val path="/scenes/$i"
                text(scene.title,120,"$path/title");text(scene.narrative,8000,"$path/narrative")
                if(scene.ending&&scene.choices.isNotEmpty()) error("E_ENDING_CHOICES","$path/choices")
                if(!scene.ending&&scene.choices.isEmpty()) error("E_NO_CHOICES","$path/choices")
                if(scene.choices.size>12) { error("E_LIMIT","$path/choices");return@forEachIndexed }
                val choiceIds=mutableSetOf<String>()
                scene.choices.forEachIndexed { j,choice ->
                    val cp="$path/choices/$j"
                    id(choice.id,"$cp/id");text(choice.label,160,"$cp/label")
                    if(!choiceIds.add(choice.id)) error("E_DUPLICATE","$cp/id")
                    if(choice.target !in sceneIds) error("E_REF","$cp/target")
                    if(choice.conditions.size>8||choice.effects.size>8) { error("E_LIMIT",cp);return@forEachIndexed }
                    choice.conditions.forEachIndexed { k,c ->
                        val at="$cp/conditions/$k"
                        when(c) {
                            is AdventureCondition.HasItem -> {
                                if(c.itemId !in itemIds) error("E_REF",at)
                                if(c.minimum !in 1..9999) error("E_QUANTITY",at)
                            }
                            is AdventureCondition.FlagEquals -> if(c.flagId !in flagIds) error("E_REF",at)
                        }
                    }
                    choice.effects.forEachIndexed { k,e ->
                        val at="$cp/effects/$k"
                        when(e) {
                            is AdventureEffect.AdjustItem -> {
                                if(e.itemId !in itemIds) error("E_REF",at)
                                if(e.delta==0||e.delta !in -9999..9999) error("E_QUANTITY",at)
                            }
                            is AdventureEffect.SetFlag -> if(e.flagId !in flagIds) error("E_REF",at)
                        }
                    }
                }
                if(!scene.ending&&scene.choices.isNotEmpty()&&scene.choices.all { it.conditions.isNotEmpty() })
                    warn("W_CONDITIONAL_DEAD_END","$path/choices")
            }
            if(diagnostics.any { !it.warning }) return AdventureValidation(null,frozen(diagnostics))
            val byId=input.scenes.associateBy { it.id }
            val reached=mutableSetOf<String>()
            val queue=ArrayDeque<String>()
            queue.add(input.entry)
            while(queue.isNotEmpty()) {
                val next=queue.removeFirst()
                if(reached.add(next)) byId.getValue(next).choices.forEach { queue.add(it.target) }
            }
            if(input.scenes.none { it.ending&&it.id in reached }) error("E_NO_REACHABLE_END","/scenes")
            input.scenes.forEachIndexed { i,scene -> if(scene.id !in reached) warn("W_UNREACHABLE","/scenes/$i") }
            if(diagnostics.any { !it.warning }) return AdventureValidation(null,frozen(diagnostics))
            val copy=input.copy(items=frozen(input.items),flags=frozen(input.flags),scenes=frozen(input.scenes.map { scene ->
                scene.copy(choices=frozen(scene.choices.map { choice ->
                    choice.copy(conditions=frozen(choice.conditions),effects=frozen(choice.effects))
                }))
            }))
            return AdventureValidation(ValidatedAdventure(copy),frozen(diagnostics))
        }
    }
}
