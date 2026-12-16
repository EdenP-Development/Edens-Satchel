package com.playereden.edensatchel.core

import kotlin.random.Random

enum class Die(val sides: Int) {
    D4(4), D6(6), D8(8), D10(10), D12(12), D20(20), D100(100)
}

data class RollRequest(val die: Die, val count: Int = 1, val modifier: Int = 0) {
    init {
        require(count in 1..20)
        require(modifier in -999..999)
    }
}

data class RollResult(val request: RollRequest, val faces: List<Int>) {
    init {
        require(faces.size == request.count)
        require(faces.all { it in 1..request.die.sides })
    }
    val subtotal: Int get() = faces.sum()
    val total: Int get() = subtotal + request.modifier
}

/** Resolve exactly once per accepted action; rendering never invokes randomness. */
class DiceRoller(private val random: Random = Random.Default) {
    fun roll(request: RollRequest): RollResult =
        RollResult(request, List(request.count) { random.nextInt(1, request.die.sides + 1) })
}
