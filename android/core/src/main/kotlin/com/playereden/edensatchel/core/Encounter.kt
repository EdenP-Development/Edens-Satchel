package com.playereden.edensatchel.core

import java.util.Base64
import java.nio.ByteBuffer
import java.nio.CharBuffer

data class EncounterParticipant(val id:Long,val name:String,val initiative:Int) {
    init {
        require(id>0 && name.isNotBlank() && name.length<=80 && name.none { it.isISOControl() })
        require(Charsets.UTF_8.newEncoder().canEncode(CharBuffer.wrap(name)))
        require(initiative in -999999..999999)
    }
}
data class Encounter(val nextId:Long=1,val participants:List<EncounterParticipant> = emptyList(),
    val round:Int=0,val activeId:Long?=null) {
    init {
        require(nextId>0 && participants.size<=64 && round in 0..999999)
        require(participants.map { it.id }.distinct().size==participants.size && participants.all { it.id<nextId })
        require(if(round==0) activeId==null else participants.any { it.id==activeId })
    }
    fun ordered():List<EncounterParticipant> = participants.sortedWith(compareByDescending<EncounterParticipant>{it.initiative}.thenBy{it.id})
    fun add(name:String,initiative:Int):Encounter {
        require(round==0 && participants.size<64 && nextId<Long.MAX_VALUE)
        return copy(nextId=nextId+1,participants=participants+EncounterParticipant(nextId,name.trim(),initiative))
    }
    fun update(item:EncounterParticipant):Encounter {
        require(round==0 && participants.any { it.id==item.id })
        return copy(participants=participants.map { if(it.id==item.id) item else it })
    }
    fun remove(id:Long):Encounter {
        require(round==0 && participants.any { it.id==id })
        return copy(participants=participants.filterNot { it.id==id })
    }
    fun begin():Encounter {
        require(round==0 && participants.isNotEmpty())
        return copy(round=1,activeId=ordered().first().id)
    }
    fun advance():Encounter {
        require(round>0)
        val order=ordered()
        val index=order.indexOfFirst { it.id==activeId }
        if(index<order.lastIndex) return copy(activeId=order[index+1].id)
        require(round<999999)
        return copy(round=round+1,activeId=order.first().id)
    }
    fun previous():Encounter {
        require(round>0)
        val order=ordered()
        val index=order.indexOfFirst { it.id==activeId }
        if(index>0) return copy(activeId=order[index-1].id)
        if(round==1) return this
        return copy(round=round-1,activeId=order.last().id)
    }
    fun stop():Encounter=copy(round=0,activeId=null)
}
object EncounterCodec:ValueCodec<Encounter> {
    override fun encode(value:Encounter):String =
        (listOf(listOf(value.nextId,value.round,value.activeId?:0).joinToString(":"))+
            value.participants.map {
                listOf(it.id.toString(),it.initiative.toString(),Base64.getEncoder().encodeToString(it.name.toByteArray(Charsets.UTF_8))).joinToString(":")
            }).joinToString("\n")
    override fun decode(text:String):Encounter {
        require(text.length<=65536)
        val lines=text.split("\n")
        require(lines.size in 1..65)
        val header=lines.first().split(":")
        require(header.size==3)
        return Encounter(header[0].toLong(),lines.drop(1).map {
            val fields=it.split(":")
            require(fields.size==3)
            EncounterParticipant(fields[0].toLong(),Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Base64.getDecoder().decode(fields[2]))).toString(),fields[1].toInt())
        },header[1].toInt(),header[2].toLong().let { if(it==0L) null else it })
    }
}
