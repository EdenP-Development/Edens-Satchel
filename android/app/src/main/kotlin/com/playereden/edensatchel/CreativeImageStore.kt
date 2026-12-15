package com.playereden.edensatchel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import com.playereden.edensatchel.core.CreativeImageRef
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Single process owner; call only on the serial storage worker. No provider paths retained. */
internal class CreativeImageStore(private val directory:File) {
    companion object {
        const val MAX_SOURCE=8*1024*1024
        const val MAX_IMAGE=4*1024*1024
        const val MAX_SIDE=1024
        const val MAX_TOTAL=64L*1024*1024
        private fun digest(bytes:ByteArray)=CreativeImageRef(
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) })
    }
    private fun backend(ref:CreativeImageRef)=AtomicRecordBackend(File(directory,ref.sha256+".png"))
    @Synchronized fun read(ref:CreativeImageRef):ByteArray? = runCatching {
        val bytes=backend(ref).read(MAX_IMAGE) ?: return null
        require(bytes.size<=MAX_IMAGE&&digest(bytes)==ref)
        bytes
    }.getOrNull()
    @Synchronized fun importImage(input:InputStream):CreativeImageRef {
        val source=input.use {
            val output=ByteArrayOutputStream()
            val buffer=ByteArray(8192)
            while(true) {
                val n=it.read(buffer)
                if(n<0)break
                require(n>0&&output.size()+n<=MAX_SOURCE)
                output.write(buffer,0,n)
            }
            output.toByteArray()
        }
        val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeByteArray(source,0,source.size,bounds)
        require(bounds.outMimeType in setOf("image/jpeg","image/png","image/webp"))
        require(bounds.outWidth in 1..16384 && bounds.outHeight in 1..16384)
        var sample=1
        while(maxOf(bounds.outWidth,bounds.outHeight)/sample>MAX_SIDE*2) sample*=2
        val options=BitmapFactory.Options().apply { inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888 }
        val decoded=BitmapFactory.decodeByteArray(source,0,source.size,options) ?: error("Invalid image")
        // Platform EXIF supports JPEG on every supported API; other supported formats
        // may expose orientation depending on platform. Missing/malformed tags default to normal.
        val orientation=runCatching { ExifInterface(ByteArrayInputStream(source))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL) }.getOrDefault(1)
        val normalized=try {
            val ratio=minOf(1.0,MAX_SIDE.toDouble()/maxOf(decoded.width,decoded.height))
            val scaled=Bitmap.createScaledBitmap(decoded,maxOf(1,(decoded.width*ratio).toInt()),maxOf(1,(decoded.height*ratio).toInt()),true)
            try {
                val matrix=Matrix().apply {
                    when(orientation) {
                        2 -> setScale(-1f,1f)
                        3 -> setRotate(180f)
                        4 -> setScale(1f,-1f)
                        5 -> { setRotate(90f); postScale(-1f,1f) }
                        6 -> setRotate(90f)
                        7 -> { setRotate(270f); postScale(-1f,1f) }
                        8 -> setRotate(270f)
                    }
                }
                val oriented=if(matrix.isIdentity) scaled else Bitmap.createBitmap(scaled,0,0,scaled.width,scaled.height,matrix,true)
                try {
                    val output=ByteArrayOutputStream()
                    check(oriented.compress(Bitmap.CompressFormat.PNG,100,output))
                    output.toByteArray().also { require(it.size<=MAX_IMAGE) }
                } finally { if(oriented!==scaled) oriented.recycle() }
            } finally { if(scaled!==decoded) scaled.recycle() }
        } finally { decoded.recycle() }
        val ref=digest(normalized)
        check(directory.isDirectory||directory.mkdirs())
        val store=backend(ref)
        val existing=store.read(MAX_IMAGE)
        if(existing!=null) {
            check(existing.contentEquals(normalized)) { "Existing image invalid; preserved" }
            return ref
        }
        val files=directory.listFiles() ?: error("Image directory unavailable")
        require(files.all { it.isFile && !java.nio.file.Files.isSymbolicLink(it.toPath()) })
        val total=files.sumOf { it.length() }
        require(total<=MAX_TOTAL-normalized.size)
        store.replace(normalized)
        check(read(ref)?.contentEquals(normalized)==true)
        return ref
    }
}
