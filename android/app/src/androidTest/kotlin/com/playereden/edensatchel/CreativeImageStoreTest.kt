package com.playereden.edensatchel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class CreativeImageStoreTest {
    @Test fun normalizeDeduplicateAndProtectCorruption() {
        val directory=File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,"image-qa-"+System.nanoTime())
        try {
            val source=ByteArrayOutputStream()
            val bitmap=Bitmap.createBitmap(1400,700,Bitmap.Config.ARGB_8888)
            try { bitmap.eraseColor(android.graphics.Color.GREEN);assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,source)) }
            finally { bitmap.recycle() }
            val bytes=source.toByteArray()
            val store=CreativeImageStore(directory)
            val ref=store.importImage(ByteArrayInputStream(bytes))
            val saved=store.read(ref)!!
            val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            BitmapFactory.decodeByteArray(saved,0,saved.size,bounds)
            assertEquals(1024,bounds.outWidth)
            assertEquals(512,bounds.outHeight)
            assertEquals(ref,store.importImage(ByteArrayInputStream(bytes)))
            assertEquals(1,directory.listFiles()!!.size)
            val file=File(directory,ref.sha256+".png")
            file.writeBytes(byteArrayOf(1,2,3))
            assertNull(store.read(ref))
            assertTrue(runCatching { store.importImage(ByteArrayInputStream(bytes)) }.isFailure)
            assertArrayEquals(byteArrayOf(1,2,3),file.readBytes())
            assertTrue(runCatching { store.importImage(ByteArrayInputStream("not an image".toByteArray())) }.isFailure)
        } finally { directory.deleteRecursively() }
    }
}
