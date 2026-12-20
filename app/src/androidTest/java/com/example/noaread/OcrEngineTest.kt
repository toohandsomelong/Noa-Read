package com.example.noaread

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class OcrEngineTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val ocr = MlKitOcr()

    private fun bitmapFromAsset(name: String): Bitmap =
        context.assets.open(name).use { BitmapFactory.decodeStream(it) }

    private fun linesOf(bitmap: Bitmap): List<OcrLine> =
        runBlocking { ocr.read(BitmapPhoto(bitmap)) }

    @Test
    fun readsPrintedVietnamesePageWithPositions() {
        val lines = linesOf(bitmapFromAsset("printed_page.jpg"))
        val text = lines.joinToString(" ") { it.text }
        assertTrue(text, text.contains("Hôm nay"))
        assertTrue(text, text.contains("trời đẹp"))
        assertTrue(text, text.contains("đi chợ"))
        assertTrue(lines.all { it.width > 0 && it.height > 0 && it.left >= 0 && it.top >= 0 })
    }

    @Test
    fun blankImageReturnsNothing() {
        val lines = linesOf(bitmapFromAsset("blank.jpg"))
        assertTrue("expected no lines but got: $lines", lines.isEmpty())
    }

    @Test
    fun rotatedPhotoIsReadUpright() {
        val original = bitmapFromAsset("printed_page.jpg")
        val rotated = Bitmap.createBitmap(
            original, 0, 0, original.width, original.height,
            Matrix().apply { postRotate(-90f) }, true,
        )
        val file = File(context.cacheDir, "rotated_test.jpg")
        FileOutputStream(file).use { rotated.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        try {
            val photo = runBlocking { ImageLoader.load(context, Uri.fromFile(file)) }
            assertTrue("photo did not load", photo != null)
            val lines = runBlocking { ocr.read(photo!!) }
            val text = lines.joinToString(" ") { it.text }
            assertFalse(text.isBlank())
            assertTrue(text, text.contains("Hôm nay"))
        } finally {
            file.delete()
        }
    }
}
