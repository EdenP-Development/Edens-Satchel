package com.playereden.edensatchel.core

/** Newest first. Store the resolved values, never a recipe for re-rolling. */
object RollHistory {
    const val LIMIT = 30
    fun append(existing: List<RollResult>, result: RollResult): List<RollResult> =
        (listOf(RollResult(result.request, result.faces.toList())) + existing).take(LIMIT)

    fun encode(entries: List<RollResult>): String {
        require(entries.size <= LIMIT)
        return entries.joinToString("\n") {
            listOf(it.request.die.sides, it.request.modifier, it.faces.joinToString(",")).joinToString(":")
        }
    }
    fun decode(text: String): List<RollResult> {
        require(text.length <= 4096)
        if (text.isEmpty()) return emptyList()
        val lines = text.split("\n")
        require(lines.size <= LIMIT)
        return lines.map { line ->
            val fields = line.split(":")
            require(fields.size == 3)
            val die = Die.entries.firstOrNull { it.sides == fields[0].toInt() }
                ?: throw IllegalArgumentException("Unknown die")
            val faces = fields[2].split(",").map { it.toInt() }
            RollResult(RollRequest(die, faces.size, fields[1].toInt()), faces)
        }
    }
}

object RollHistoryCodec : ValueCodec<List<RollResult>> {
    override fun encode(value: List<RollResult>) = RollHistory.encode(value)
    override fun decode(text: String) = RollHistory.decode(text)
}
