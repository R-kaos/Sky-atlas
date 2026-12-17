package com.atlassky.app.vision

import android.graphics.Bitmap
import android.media.Image
import com.atlassky.core.Label
import com.atlassky.core.ScreenReading
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** One request, one bounded bitmap. ML Kit owns the bitmap until task completion. */
internal class VisionAnalyzer {
    private val engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun read(image: Image, done: (ScreenReading?, String) -> Unit) {
        val plane = image.planes.first()
        require(plane.pixelStride == 4 && plane.rowStride >= image.width * 4)
        val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        try {
            // Copy one row at a time to exclude row padding (including truncated last row).
            val buffer = plane.buffer
            val row = IntArray(image.width)
            for (y in 0 until image.height) {
                var i = y * plane.rowStride
                for (x in row.indices) {
                    row[x] = android.graphics.Color.rgb(buffer.get(i).toInt() and 255,
                        buffer.get(i + 1).toInt() and 255, buffer.get(i + 2).toInt() and 255)
                    i += 4
                }
                bitmap.setPixels(row, 0, image.width, 0, y, image.width, 1)
            }
            recognize(bitmap, done)
        } catch (e: RuntimeException) {
            bitmap.recycle()
            throw e
        }
    }

    /** Takes ownership of the bitmap, including for synthetic Android tests. */
    internal fun recognize(bitmap: Bitmap, done: (ScreenReading?, String) -> Unit) {
        engine.process(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
            try {
                if (!task.isSuccessful) {
                    done(null, "O leitor local não conseguiu analisar este quadro.")
                } else {
                    val lines = task.result.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                        val bounds = line.boundingBox ?: return@mapNotNull null
                        Label(line.text, bounds.exactCenterX() / bitmap.width, bounds.exactCenterY() / bitmap.height)
                    }
                    val reading = ScreenReading.from(lines)
                    when {
                        reading == null -> done(null, "Possível tela de autenticação. Leitura descartada.")
                        reading.labels.isEmpty() -> done(null, "Nenhum texto legível neste quadro.")
                        else -> done(reading, "Leitura pronta · disponível por 45 s")
                    }
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun close() = engine.close()
}
