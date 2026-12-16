package com.playereden.edensatchel

import com.playereden.edensatchel.core.*
import java.io.InputStream
import java.io.OutputStream

/** Definition-only export. Never includes journey or tabletop records. */
internal object AdventureDocument {
    fun writeAndVerify(definition:ValidatedAdventure,output:()->OutputStream?,input:()->InputStream?):Boolean {
        return try {
            val bytes=AdventureExport.encode(definition)
            val stream=output()?:return false
            stream.use { it.write(bytes);it.flush() }
            val readback=input()?.use { source ->
                val buffer=ByteArray(AdventureImport.MAX_BYTES+1)
                var total=0
                while(total<buffer.size) {
                    val count=source.read(buffer,total,buffer.size-total)
                    if(count<0)break
                    require(count>0)
                    total+=count
                }
                require(total<=AdventureImport.MAX_BYTES)
                buffer.copyOf(total)
            }?:return false
            readback.contentEquals(bytes)
        }catch(_:Exception){false}
    }
}
