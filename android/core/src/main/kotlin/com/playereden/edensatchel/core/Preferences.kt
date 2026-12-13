package com.playereden.edensatchel.core

/** Product preferences never override system accessibility policy. */
data class Preferences(val reduceMotion: Boolean = false, val rollSound: Boolean = true, val tactile: Boolean = true)
object PreferencesCodec : ValueCodec<Preferences> {
    override fun encode(value: Preferences): String =
        if (value.rollSound && value.tactile) value.reduceMotion.toString()
        else listOf(value.reduceMotion,value.rollSound,value.tactile).joinToString(",")
    private fun strict(text: String): Boolean = when(text) {
        "true" -> true
        "false" -> false
        else -> throw IllegalArgumentException("Invalid preference")
    }
    override fun decode(text: String): Preferences {
        val parts=text.split(",")
        return when(parts.size) {
            1 -> Preferences(strict(parts[0]))
            3 -> Preferences(strict(parts[0]),strict(parts[1]),strict(parts[2]))
            else -> throw IllegalArgumentException("Invalid preference")
        }
    }
}
fun motionAllowed(preferences: Preferences, systemAllowsMotion: Boolean): Boolean =
    systemAllowsMotion && !preferences.reduceMotion
