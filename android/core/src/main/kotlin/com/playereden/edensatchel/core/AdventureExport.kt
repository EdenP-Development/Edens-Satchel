package com.playereden.edensatchel.core

/** Stable compact JSON exchange encoding; definition identity remains binary v1. */
object AdventureExport {
    private fun quote(value:String):String {
        require(Charsets.UTF_8.newEncoder().canEncode(value))
        return buildString {
            append('"')
            for(c in value) when(c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if(c<' ') { append("\\u");append(c.code.toString(16).padStart(4,'0')) } else append(c)
            }
            append('"')
        }
    }
    private fun obj(vararg pairs:Pair<String,String>)=pairs.joinToString(",",prefix="{",postfix="}") { quote(it.first)+":"+it.second }
    private fun <T> arr(values:List<T>,encode:(T)->String)=values.joinToString(",",prefix="[",postfix="]",transform=encode)
    private fun condition(c:AdventureCondition)=when(c) {
        is AdventureCondition.HasItem -> obj("type" to quote("hasItem"),"itemId" to quote(c.itemId),"minimum" to c.minimum.toString())
        is AdventureCondition.FlagEquals -> obj("type" to quote("flagEquals"),"flagId" to quote(c.flagId),"value" to c.value.toString())
    }
    private fun effect(e:AdventureEffect)=when(e) {
        is AdventureEffect.AdjustItem -> obj("type" to quote("adjustItem"),"itemId" to quote(e.itemId),"delta" to e.delta.toString())
        is AdventureEffect.SetFlag -> obj("type" to quote("setFlag"),"flagId" to quote(e.flagId),"value" to e.value.toString())
    }
    private fun choice(c:AdventureChoice)=obj("id" to quote(c.id),"label" to quote(c.label),"target" to quote(c.target),
        "conditions" to arr(c.conditions,::condition),"effects" to arr(c.effects,::effect))
    private fun scene(s:AdventureScene)=obj("id" to quote(s.id),"title" to quote(s.title),"narrative" to quote(s.narrative),
        "ending" to s.ending.toString(),"choices" to arr(s.choices,::choice))
    fun encode(adventure:ValidatedAdventure):ByteArray {
        val d=adventure.definition
        val bytes=obj("format" to d.format.toString(),"id" to quote(d.id),"revision" to d.revision.toString(),
            "title" to quote(d.title),"entry" to quote(d.entry),
            "items" to arr(d.items) { obj("id" to quote(it.id),"title" to quote(it.title)) },
            "flags" to arr(d.flags,::quote),"scenes" to arr(d.scenes,::scene)).toByteArray(Charsets.UTF_8)
        require(bytes.size<=AdventureImport.MAX_BYTES) { "Exchange size limit exceeded" }
        val roundtrip=AdventureImport.validate(bytes).definition
        require(roundtrip!=null&&roundtrip.definition==d) { "Definition not exchange-compatible" }
        return bytes
    }
}
