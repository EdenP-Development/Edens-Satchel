package com.playereden.edensatchel.core

import java.util.Base64

data class TableCounter(val id: Long, val name: String, val value: Int) {
    init {
        require(id > 0 && name.isNotBlank() && name.length <= 48 && name.none { it.isISOControl() })
        require(value in -999999..999999)
    }
}
data class CounterBoard(val nextId: Long = 1, val entries: List<TableCounter> = emptyList()) {
    init {
        require(nextId > 0 && entries.size <= 24)
        require(entries.map { it.id }.distinct().size == entries.size)
        require(entries.all { it.id < nextId })
    }
    fun add(name: String, value: Int): CounterBoard {
        require(entries.size < 24 && nextId < Long.MAX_VALUE)
        return copy(nextId=nextId+1, entries=entries+TableCounter(nextId,name.trim(),value))
    }
    fun adjust(id: Long, delta: Int): CounterBoard = copy(entries=entries.map {
        if(it.id==id) it.copy(value=(it.value.toLong()+delta).coerceIn(-999999,999999).toInt()) else it
    })
    fun remove(id: Long): CounterBoard = copy(entries=entries.filterNot { it.id==id })
}
object CounterBoardCodec : ValueCodec<CounterBoard> {
    override fun encode(value: CounterBoard): String =
        (listOf(value.nextId.toString())+value.entries.map {
            listOf(it.id.toString(),it.value.toString(),Base64.getEncoder().encodeToString(it.name.toByteArray(Charsets.UTF_8))).joinToString(":")
        }).joinToString("\n")
    override fun decode(text: String): CounterBoard {
        require(text.length <= 16384)
        val lines=text.split("\n")
        require(lines.size in 1..25)
        return CounterBoard(lines.first().toLong(),lines.drop(1).map {
            val parts=it.split(":")
            require(parts.size==3)
            val name=Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(Base64.getDecoder().decode(parts[2]))).toString()
            TableCounter(parts[0].toLong(),name,parts[1].toInt())
        })
    }
}
