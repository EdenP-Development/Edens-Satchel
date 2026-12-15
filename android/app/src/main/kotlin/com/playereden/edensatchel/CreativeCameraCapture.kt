package com.playereden.edensatchel

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** One private, temporary output per capture. Never grants access to saved assets. */
internal class CreativeCameraCapture(private val cache:File) {
    private val directory=File(cache,"creative-camera")
    fun prepare(context:Context):Pair<File,Uri> {
        check(directory.isDirectory||directory.mkdirs())
        check(!java.nio.file.Files.isSymbolicLink(directory.toPath()))
        val file=File(directory,UUID.randomUUID().toString()+".jpg")
        check(file.createNewFile())
        return try { file to FileProvider.getUriForFile(context,context.packageName+".creative-camera",file) }
        catch(e:Exception) { file.delete();throw e }
    }
    fun discard(file:File) {
        if(file.parentFile==directory&&file.name.matches(Regex("[0-9a-f-]{36}\\.jpg"))) file.delete()
    }
    /** Clean orphaned captures only at process initialization, before launching any camera. */
    fun cleanOrphans() {
        if(java.nio.file.Files.isSymbolicLink(directory.toPath()))return
        directory.listFiles()?.forEach { discard(it) }
    }
}
