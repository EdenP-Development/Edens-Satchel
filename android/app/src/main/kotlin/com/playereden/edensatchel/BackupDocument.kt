package com.playereden.edensatchel

import com.playereden.edensatchel.core.SatchelBackup
import java.io.InputStream
import java.io.OutputStream

/** Bounded portable document I/O. Caller selects destination via Android SAF. */
internal object BackupDocument {
    fun readBounded(input: InputStream): ByteArray {
        val buffer=ByteArray(SatchelBackup.MAX_BYTES+1)
        var total=0
        while(total<buffer.size) {
            val count=input.read(buffer,total,buffer.size-total)
            if(count<0) break
            require(count>0) { "No read progress" }
            total+=count
        }
        require(total<=SatchelBackup.MAX_BYTES) { "Backup too large" }
        return buffer.copyOf(total)
    }
    fun writeAndVerify(bytes: ByteArray, output: ()->OutputStream?, input: ()->InputStream?): Boolean {
        return try {
            SatchelBackup.decode(bytes)
            val stream=output() ?: return false
            stream.use { it.write(bytes);it.flush() }
            val readback=input()?.use(::readBounded) ?: return false
            readback.contentEquals(bytes)
        } catch(_:Exception) { false }
    }
}
