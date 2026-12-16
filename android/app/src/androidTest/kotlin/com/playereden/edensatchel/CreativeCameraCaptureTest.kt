package com.playereden.edensatchel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CreativeCameraCaptureTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun providerOutputNormalizesAndTemporaryFileCanBeDiscarded() {
        val capture=CreativeCameraCapture(context.cacheDir)
        val (file,uri)=capture.prepare(context)
        val destination=File(context.cacheDir,"camera-normalized-qa-"+System.nanoTime())
        try {
            assertEquals(context.packageName+".creative-camera",uri.authority)
            assertEquals("content",uri.scheme)
            assertTrue(file.isFile)
            val bitmap=Bitmap.createBitmap(64,32,Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(android.graphics.Color.GREEN)
                context.contentResolver.openOutputStream(uri,"w")!!.use {
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG,100,it))
                }
            } finally { bitmap.recycle() }
            val store=CreativeImageStore(destination)
            val ref=store.importImage(context.contentResolver.openInputStream(uri)!!)
            val saved=store.read(ref)!!
            capture.discard(file)
            assertFalse(file.exists())
            assertArrayEquals(saved,store.read(ref))
            val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            BitmapFactory.decodeByteArray(saved,0,saved.size,bounds)
            assertEquals(64,bounds.outWidth)
            assertEquals(32,bounds.outHeight)
        } finally { capture.discard(file);destination.deleteRecursively() }
    }

    @Test fun captureScopeAndCleanupProtectUnrelatedFiles() {
        val capture=CreativeCameraCapture(context.cacheDir)
        val (first,firstUri)=capture.prepare(context)
        val (second,secondUri)=capture.prepare(context)
        val outside=File(context.cacheDir,"camera-unrelated-"+System.nanoTime()+".jpg")
        val inside=File(first.parentFile!!,"unrelated-"+System.nanoTime()+".txt")
        try {
            outside.writeText("outside")
            inside.writeText("inside")
            assertNotEquals(firstUri,secondUri)
            assertTrue(runCatching {
                FileProvider.getUriForFile(context,context.packageName+".creative-camera",outside)
            }.isFailure)
            capture.discard(first)
            assertFalse(first.exists())
            assertTrue(second.exists())
            capture.discard(outside)
            capture.cleanOrphans()
            assertFalse(second.exists())
            assertEquals("outside",outside.readText())
            assertEquals("inside",inside.readText())
        } finally {
            capture.discard(first);capture.discard(second);outside.delete();inside.delete()
        }
    }
}
