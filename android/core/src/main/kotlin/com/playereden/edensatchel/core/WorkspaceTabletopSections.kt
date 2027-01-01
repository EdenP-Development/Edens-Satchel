package com.playereden.edensatchel.core

import java.nio.ByteBuffer

/**
 * The fixed, image-free portion of a future workspace backup.
 * Section identifiers are logical names, never user-controlled file paths.
 * This is not a portable file format, restore operation, or full workspace snapshot.
 */
data class WorkspaceTabletopSnapshot(
    val legacyCounter: Counter = Counter(),
    val counters: CounterBoard = CounterBoard(),
    val history: List<RollResult> = emptyList(),
    val preferences: Preferences = Preferences(),
    val characters: CharacterLibrary = CharacterLibrary(),
    val inventory: TableInventory = TableInventory(),
    val encounter: Encounter = Encounter(),
    val presets: PlayerPresets = PlayerPresets()
)

object WorkspaceTabletopSections {
    // Match the live LocalStore limits, reserving its 13-byte version envelope.
    private const val ENVELOPE = 13
    private class Section<T>(val name: String, val recordLimit: Int, val codec: ValueCodec<T>) {
        fun encode(value: T): ByteArray {
            val bytes = codec.encode(value).toByteArray(Charsets.UTF_8)
            require(bytes.size <= recordLimit - ENVELOPE) { "Section too large: $name" }
            require(codec.decode(WorkspaceTabletopSections.strictText(bytes)) == value) { "Invalid section: $name" }
            return bytes
        }
        fun decode(bytes: ByteArray): T {
            require(bytes.size <= recordLimit - ENVELOPE) { "Section too large: $name" }
            val value = codec.decode(WorkspaceTabletopSections.strictText(bytes))
            require(encode(value).contentEquals(bytes)) { "Noncanonical section: $name" }
            return value
        }
    }
    private fun strictText(bytes: ByteArray): String =
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()

    private val legacy = Section("legacy-counter", 65536, CounterCodec)
    private val counters = Section("table-counters", 65536, CounterBoardCodec)
    private val history = Section("roll-history", 8192, RollHistoryCodec)
    private val preferences = Section("preferences", 65536, PreferencesCodec)
    private val characters = Section("characters", 524288, CharacterLibraryCodec)
    private val inventory = Section("inventory", 524288, TableInventoryCodec)
    private val encounter = Section("encounter", 65536, EncounterCodec)
    private val presets = Section("player-presets", 262144, PlayerPresetsCodec)
    private val sections = listOf(legacy, counters, history, preferences, characters, inventory, encounter, presets)
    val names: Set<String> get() = sections.map { it.name }.toSet()

    fun encode(value: WorkspaceTabletopSnapshot): Map<String, ByteArray> = linkedMapOf(
        legacy.name to legacy.encode(value.legacyCounter),
        counters.name to counters.encode(value.counters),
        history.name to history.encode(value.history),
        preferences.name to preferences.encode(value.preferences),
        characters.name to characters.encode(value.characters),
        inventory.name to inventory.encode(value.inventory),
        encounter.name to encounter.encode(value.encounter),
        presets.name to presets.encode(value.presets)
    )

    /** All fixed sections are required. Missing data is never silently defaulted. */
    fun decode(input: Map<String, ByteArray>): WorkspaceTabletopSnapshot {
        require(input.keys == names) { "Missing or unknown tabletop section" }
        // Bound the complete input before any copying or decoding.
        sections.forEach { require(input.getValue(it.name).size <= it.recordLimit - ENVELOPE) }
        val data = input.mapValues { it.value.copyOf() }
        return WorkspaceTabletopSnapshot(
            legacy.decode(data.getValue(legacy.name)),
            counters.decode(data.getValue(counters.name)),
            history.decode(data.getValue(history.name)),
            preferences.decode(data.getValue(preferences.name)),
            characters.decode(data.getValue(characters.name)),
            inventory.decode(data.getValue(inventory.name)),
            encounter.decode(data.getValue(encounter.name)),
            presets.decode(data.getValue(presets.name))
        )
    }
}
