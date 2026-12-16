package com.playereden.edensatchel.core

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.util.Base64

private fun validInventoryText(value:String,max:Int,multiline:Boolean=false):Boolean =
    value.length<=max && value.none { it.isISOControl() && !(multiline&&it=='\n') } &&
        runCatching { Charsets.UTF_8.newEncoder().encode(CharBuffer.wrap(value)) }.isSuccess

data class InventoryItem(val id:Long,val name:String,val quantity:Int=1,
    val category:String="",val notes:String="") {
    init {
        require(id>0 && name.isNotBlank() && validInventoryText(name,80))
        require(quantity in 0..999999)
        require(validInventoryText(category,48) && validInventoryText(notes,512,true))
    }
}
data class TableInventory(val nextId:Long=1,val entries:List<InventoryItem> = emptyList()) {
    init {
        require(nextId>0 && entries.size<=128)
        require(entries.map { it.id }.distinct().size==entries.size && entries.all { it.id<nextId })
    }
    fun add(name:String,quantity:Int=1,category:String="",notes:String=""):TableInventory {
        require(entries.size<128 && nextId<Long.MAX_VALUE)
        return copy(nextId=nextId+1,entries=entries+InventoryItem(nextId,name.trim(),quantity,category.trim(),notes))
    }
    fun update(item:InventoryItem):TableInventory {
        require(entries.any { it.id==item.id })
        return copy(entries=entries.map { if(it.id==item.id) item else it })
    }
    fun adjust(id:Long,delta:Int):TableInventory {
        val item=entries.single { it.id==id }
        return update(item.copy(quantity=(item.quantity.toLong()+delta).coerceIn(0,999999).toInt()))
    }
    fun remove(id:Long):TableInventory {
        require(entries.any { it.id==id })
        return copy(entries=entries.filterNot { it.id==id })
    }
}
object TableInventoryCodec:ValueCodec<TableInventory> {
    private fun encodeText(value:String)=Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decodeText(value:String)=Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Base64.getDecoder().decode(value))).toString()
    override fun encode(value:TableInventory):String =
        (listOf(value.nextId.toString())+value.entries.map {
            listOf(it.id.toString(),it.quantity.toString(),encodeText(it.name),encodeText(it.category),encodeText(it.notes)).joinToString(":")
        }).joinToString("\n")
    override fun decode(text:String):TableInventory {
        require(text.length<=524288)
        val lines=text.split("\n")
        require(lines.size in 1..129)
        return TableInventory(lines.first().toLong(),lines.drop(1).map {
            val fields=it.split(":")
            require(fields.size==5)
            InventoryItem(fields[0].toLong(),decodeText(fields[2]),fields[1].toInt(),decodeText(fields[3]),decodeText(fields[4]))
        })
    }
}
