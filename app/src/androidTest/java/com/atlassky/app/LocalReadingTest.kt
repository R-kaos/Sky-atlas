package com.atlassky.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.atlassky.app.vision.VisionAnalyzer
import com.atlassky.core.ScreenReading
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class LocalReadingTest {
    @Test fun bundledRecognizerLocatesSyntheticLabel() {
        val bitmap = Bitmap.createBitmap(960, 600, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.WHITE)
            drawText("CONTINUAR", 55f, 120f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 64f
                color = Color.BLACK
            })
        }
        val latch = CountDownLatch(1)
        val engine = VisionAnalyzer()
        try {
            var reading: ScreenReading? = null
            engine.recognize(bitmap) { result, _ ->
                reading = result
                latch.countDown()
            }
            assertTrue(latch.await(30, TimeUnit.SECONDS))
            val found = reading?.find("continuar").orEmpty()
            assertTrue(found.any { it.y < .33f })
        } finally {
            engine.close()
        }
    }
}
