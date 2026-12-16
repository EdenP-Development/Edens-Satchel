package com.playereden.edensatchel.core

import java.util.Base64
import java.nio.ByteBuffer
import java.nio.CharBuffer

private fun validText(text: String, max: Int, multiline: Boolean = false): Boolean =
    text.length <= max && text.none { it.isISOControl() && !(multiline && it == '\n') } &&
        runCatching { Charsets.UTF_8.newEncoder().encode(CharBuffer.wrap(text)) }.isSuccess

data class CharacterAttribute(val label: String, val value: String) {
    init {
        require(label.isNotBlank() && validText(label, 48))
        require(validText(value, 120))
    }
}

data class CharacterSheet(
    val id: Long,
    val name: String,
    val description: String = "",
    val notes: String = "",
    val attributes: List<CharacterAttribute> = emptyList()
) {
    init {
        require(id > 0 && name.isNotBlank() && validText(name, 80))
        require(validText(description, 512, true) && validText(notes, 2048, true))
        require(attributes.size <= 16)
        require(attributes.map { it.label.trim().lowercase(java.util.Locale.ROOT) }.distinct().size == attributes.size)
    }
}

data class CharacterLibrary(val nextId: Long = 1, val entries: List<CharacterSheet> = emptyList()) {
    init {
        require(nextId > 0 && entries.size <= 32)
        require(entries.map { it.id }.distinct().size == entries.size && entries.all { it.id < nextId })
    }
    fun add(name: String): CharacterLibrary {
        require(entries.size < 32 && nextId < Long.MAX_VALUE)
        return copy(nextId = nextId + 1, entries = entries + CharacterSheet(nextId, name.trim()))
    }
    fun remove(id: Long): CharacterLibrary {
        require(entries.any { it.id == id })
        return copy(entries=entries.filterNot { it.id==id })
    }
    fun update(sheet: CharacterSheet): CharacterLibrary {
        require(entries.any { it.id == sheet.id })
        return copy(entries = entries.map { if (it.id == sheet.id) sheet else it })
    }
}

object CharacterLibraryCodec : ValueCodec<CharacterLibrary> {
    private fun encodeText(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
    private fun decodeText(text: String): String = Charsets.UTF_8.newDecoder()
        .decode(ByteBuffer.wrap(Base64.getDecoder().decode(text))).toString()
    override fun encode(value: CharacterLibrary): String =
        (listOf(value.nextId.toString()) + value.entries.map { sheet ->
            (listOf(sheet.id.toString(), encodeText(sheet.name), encodeText(sheet.description), encodeText(sheet.notes)) +
                sheet.attributes.flatMap { listOf(encodeText(it.label), encodeText(it.value)) }).joinToString(":")
        }).joinToString("\n")
    override fun decode(text: String): CharacterLibrary {
        require(text.length <= 524288)
        val lines = text.split("\n")
        require(lines.size in 1..33)
        return CharacterLibrary(lines.first().toLong(), lines.drop(1).map { line ->
            val fields = line.split(":")
            require(fields.size in 4..36 && fields.size % 2 == 0)
            CharacterSheet(fields[0].toLong(), decodeText(fields[1]), decodeText(fields[2]), decodeText(fields[3]),
                fields.drop(4).chunked(2).map { CharacterAttribute(decodeText(it[0]), decodeText(it[1])) })
        })
    }
}
