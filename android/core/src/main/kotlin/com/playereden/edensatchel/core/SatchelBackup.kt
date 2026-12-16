package com.playereden.edensatchel.core

import java.security.MessageDigest
import java.util.Base64
import java.nio.ByteBuffer

/** Portable user data only. No executable content, paths, credentials or live sessions. */
data class SatchelSnapshot(val counters: CounterBoard, val history: List<RollResult>, val preferences: Preferences)
data class BackupPreview(val counterCount: Int, val rollCount: Int, val preferences: Preferences)
object SatchelBackup {
    const val MAX_BYTES = 65536
    private const val HEADER = "eden-satchel-backup"
    private const val VERSION = "1"
    private fun hash(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun pack(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
    private fun unpack(text: String): String =
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Base64.getDecoder().decode(text))).toString()
    fun encode(snapshot: SatchelSnapshot): ByteArray {
        val body = listOf(HEADER,VERSION,
            "counters:"+pack(CounterBoardCodec.encode(snapshot.counters)),
            "history:"+pack(RollHistoryCodec.encode(snapshot.history)),
            "preferences:"+pack(PreferencesCodec.encode(snapshot.preferences))).joinToString("\n")
        val bytes=(body+"\nsha256:"+hash(body.toByteArray(Charsets.UTF_8))).toByteArray(Charsets.UTF_8)
        require(bytes.size<=MAX_BYTES)
        require(decode(bytes)==snapshot)
        return bytes
    }
    fun decode(bytes: ByteArray): SatchelSnapshot {
        require(bytes.size in 1..MAX_BYTES) { "Backup size invalid" }
        val lines=Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString().split("\n")
        require(lines.size==6 && lines[0]==HEADER) { "Not a Satchel backup" }
        require(lines[1]==VERSION) { "Unsupported backup version" }
        val body=lines.take(5).joinToString("\n")
        require(lines[5]=="sha256:"+hash(body.toByteArray(Charsets.UTF_8))) { "Backup checksum mismatch" }
        fun section(index:Int, name:String):String {
            require(lines[index].startsWith(name+":")) { "Missing or unexpected section" }
            return unpack(lines[index].substringAfter(":"))
        }
        return SatchelSnapshot(CounterBoardCodec.decode(section(2,"counters")),
            RollHistoryCodec.decode(section(3,"history")),PreferencesCodec.decode(section(4,"preferences")))
    }
    fun preview(bytes: ByteArray): BackupPreview {
        val snapshot=decode(bytes)
        return BackupPreview(snapshot.counters.entries.size,snapshot.history.size,snapshot.preferences)
    }
}
