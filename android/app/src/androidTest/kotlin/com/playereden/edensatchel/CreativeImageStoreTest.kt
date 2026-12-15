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
    @Test fun jpegExifOrientationsNormalizeDimensionsAndCorners() {
        val directory=File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,"orientation-qa-"+System.nanoTime())
        assertTrue(directory.mkdirs())
        try {
            val colors=intArrayOf(android.graphics.Color.RED,android.graphics.Color.GREEN,android.graphics.Color.BLUE,android.graphics.Color.YELLOW)
            val bitmap=Bitmap.createBitmap(80,48,Bitmap.Config.ARGB_8888)
            val jpeg=ByteArrayOutputStream()
            try {
                for(y in 0 until 48) for(x in 0 until 80) bitmap.setPixel(x,y,colors[(if(y>=24)2 else 0)+(if(x>=40)1 else 0)])
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG,100,jpeg))
            } finally { bitmap.recycle() }
            val expected=listOf(listOf(0,1,2,3),listOf(1,0,3,2),listOf(3,2,1,0),listOf(2,3,0,1),
                listOf(0,2,1,3),listOf(2,0,3,1),listOf(3,1,2,0),listOf(1,3,0,2))
            val store=CreativeImageStore(File(directory,"normalized"))
            for(orientation in 1..8) {
                val input=File(directory,"source.jpg")
                input.writeBytes(jpeg.toByteArray())
                android.media.ExifInterface(input.absolutePath).apply {
                    setAttribute(android.media.ExifInterface.TAG_ORIENTATION,orientation.toString())
                    saveAttributes()
                }
                val ref=input.inputStream().let(store::importImage)
                assertEquals(ref,input.inputStream().let(store::importImage))
                val bytes=store.read(ref)!!
                val actual=BitmapFactory.decodeByteArray(bytes,0,bytes.size)!!
                try {
                    assertEquals(if(orientation>=5)48 else 80,actual.width)
                    assertEquals(if(orientation>=5)80 else 48,actual.height)
                    val samples=listOf(actual.getPixel(8,8),actual.getPixel(actual.width-9,8),
                        actual.getPixel(8,actual.height-9),actual.getPixel(actual.width-9,actual.height-9))
                    samples.forEachIndexed { index,pixel ->
                        val target=colors[expected[orientation-1][index]]
                        assertTrue("orientation "+orientation+" corner "+index,
                            kotlin.math.abs(android.graphics.Color.red(pixel)-android.graphics.Color.red(target))<35 &&
                            kotlin.math.abs(android.graphics.Color.green(pixel)-android.graphics.Color.green(target))<35 &&
                            kotlin.math.abs(android.graphics.Color.blue(pixel)-android.graphics.Color.blue(target))<35)
                    }
                } finally { actual.recycle() }
            }
        } finally { directory.deleteRecursively() }
    }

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
