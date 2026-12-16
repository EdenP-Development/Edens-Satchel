package com.playereden.edensatchel.core

import java.util.Base64
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.util.Locale

private fun presetKey(value:String)=value.trim().lowercase(Locale.ROOT)

data class PlayerPreset(val id:Long,val name:String,val properties:List<CreativeProperty>) {
    init {
        require(id>0 && name.isNotBlank() && name.length<=80 && name.none { it.isISOControl() })
        require(Charsets.UTF_8.newEncoder().canEncode(CharBuffer.wrap(name)))
        require(properties.size in 1..12 && properties.map { presetKey(it.label) }.distinct().size==properties.size)
    }
    // A preset is a snapshot, not a live link. Existing values always win.
    fun applyTo(existing:List<CreativeProperty>):List<CreativeProperty> {
        val used=existing.map { presetKey(it.label) }.toSet()
        return existing+properties.filter { presetKey(it.label) !in used }.take((12-existing.size).coerceAtLeast(0))
    }
}
data class PlayerPresets(val nextId:Long=1,val entries:List<PlayerPreset> = emptyList()) {
    init {
        require(nextId>0&&entries.size<=32)
        require(entries.map { it.id }.distinct().size==entries.size && entries.all { it.id<nextId })
        require(entries.map { presetKey(it.name) }.distinct().size==entries.size)
    }
    fun add(name:String,properties:List<CreativeProperty>):PlayerPresets {
        require(entries.size<32&&nextId<Long.MAX_VALUE)
        return copy(nextId=nextId+1,entries=entries+PlayerPreset(nextId,name.trim(),properties.toList()))
    }
    fun update(preset:PlayerPreset):PlayerPresets {
        require(entries.any { it.id==preset.id })
        return copy(entries=entries.map { if(it.id==preset.id) preset.copy(properties=preset.properties.toList()) else it })
    }
    fun remove(id:Long):PlayerPresets {
        require(entries.any { it.id==id })
        return copy(entries=entries.filterNot { it.id==id })
    }
}
object PlayerPresetsCodec:ValueCodec<PlayerPresets> {
    private fun pack(value:String)=Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun unpack(value:String)=Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Base64.getDecoder().decode(value))).toString()
    override fun encode(value:PlayerPresets):String =
        (listOf(value.nextId.toString())+value.entries.map { p->
            (listOf(p.id.toString(),pack(p.name))+p.properties.flatMap { listOf(pack(it.label),pack(it.value)) }).joinToString(":")
        }).joinToString("\n")
    override fun decode(text:String):PlayerPresets {
        require(text.length<=262144)
        val lines=text.split("\n")
        require(lines.size in 1..33)
        return PlayerPresets(lines.first().toLong(),lines.drop(1).map {
            val fields=it.split(":")
            require(fields.size in 4..26 && fields.size%2==0)
            PlayerPreset(fields[0].toLong(),unpack(fields[1]),
                fields.drop(2).chunked(2).map { p->CreativeProperty(unpack(p[0]),unpack(p[1])) })
        })
    }
}
