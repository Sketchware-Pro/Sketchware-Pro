package extensions.anbui.daydream.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.widget.ImageView
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object ImageUtils {
    @JvmStatic
    fun invertColor(imageView: ImageView) {
        val negativeMatrix = floatArrayOf(
            -1.0f, 0f, 0f, 0f, 255f,  // Red
            0f, -1.0f, 0f, 0f, 255f,  // Green
            0f, 0f, -1.0f, 0f, 255f,  // Blue
            0f, 0f, 0f, 1.0f, 0f      // Alpha
        )

        val colorMatrix = ColorMatrix(negativeMatrix)
        val filter = ColorMatrixColorFilter(colorMatrix)

        imageView.colorFilter = filter
    }

    @JvmStatic
    fun invertColor(srcFilePath: String?, destFilePath: String): Boolean {
        if (srcFilePath == null) return false
        val file = File(srcFilePath)
        if (!file.exists()) return false

        if (srcFilePath.endsWith(".xml", ignoreCase = true)) {
            return invertVectorXml(srcFilePath, destFilePath)
        }

        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val originalBitmap: Bitmap = BitmapFactory.decodeFile(srcFilePath, options) ?: return false

        val config = originalBitmap.config.let {
            if (it == null || it == Bitmap.Config.HARDWARE) Bitmap.Config.ARGB_8888 else it
        }

        val invertedBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, config)

        val colorMatrix = ColorMatrix(
            floatArrayOf(
                -1.0f, 0f, 0f, 0f, 255f,  // red
                0f, -1.0f, 0f, 0f, 255f,  // green
                0f, 0f, -1.0f, 0f, 255f,  // blue
                0f, 0f, 0f, 1.0f, 0f      // alpha
            )
        )

        val canvas = Canvas(invertedBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(originalBitmap, 0f, 0f, paint)

        val tempFile = File(destFilePath + ".tmp")
        var success = false
        try {
            FileOutputStream(tempFile).use { out ->
                val format = if (destFilePath.endsWith(".jpg", ignoreCase = true) || destFilePath.endsWith(".jpeg", ignoreCase = true)) {
                    Bitmap.CompressFormat.JPEG
                } else if (destFilePath.endsWith(".webp", ignoreCase = true)) {
                    Bitmap.CompressFormat.WEBP
                } else {
                    Bitmap.CompressFormat.PNG
                }
                success = invertedBitmap.compress(format, 100, out)
            }
            if (success) {
                val destFile = File(destFilePath)
                if (destFile.exists()) destFile.delete()
                tempFile.renameTo(destFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            success = false
        } finally {
            if (tempFile.exists()) tempFile.delete()
            originalBitmap.recycle()
            invertedBitmap.recycle()
        }
        return success
    }

    @JvmStatic
    fun colorizeToSingleColor(color: Int, srcFilePath: String?, destFilePath: String): Boolean {
        if (srcFilePath == null) return false
        val file = File(srcFilePath)
        if (!file.exists()) return false

        if (srcFilePath.endsWith(".xml", ignoreCase = true)) {
            return colorizeVectorXml(color, srcFilePath, destFilePath)
        }

        if (srcFilePath.endsWith(".svg", ignoreCase = true)) {
            return colorizeSvg(color, srcFilePath, destFilePath)
        }

        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val originalBitmap: Bitmap = BitmapFactory.decodeFile(srcFilePath, options) ?: return false

        val config = originalBitmap.config.let {
            if (it == null || it == Bitmap.Config.HARDWARE) Bitmap.Config.ARGB_8888 else it
        }

        val resultBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, config)
        val canvas = Canvas(resultBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(originalBitmap, 0f, 0f, paint)

        val tempFile = File(destFilePath + ".tmp")
        var success = false
        try {
            FileOutputStream(tempFile).use { out ->
                val format = if (destFilePath.endsWith(".jpg", ignoreCase = true) || destFilePath.endsWith(".jpeg", ignoreCase = true)) {
                    Bitmap.CompressFormat.JPEG
                } else if (destFilePath.endsWith(".webp", ignoreCase = true)) {
                    Bitmap.CompressFormat.WEBP
                } else {
                    Bitmap.CompressFormat.PNG
                }
                success = resultBitmap.compress(format, 100, out)
            }
            if (success) {
                val destFile = File(destFilePath)
                if (destFile.exists()) destFile.delete()
                tempFile.renameTo(destFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            success = false
        } finally {
            if (tempFile.exists()) tempFile.delete()
            originalBitmap.recycle()
            resultBitmap.recycle()
        }
        return success
    }

    @JvmStatic
    fun colorizeVectorXml(color: Int, srcFilePath: String, destFilePath: String): Boolean {
        return try {
            val file = File(srcFilePath)
            if (!file.exists()) return false
            val content = file.readText(Charsets.UTF_8)
            val hexColor = String.format("#%08X", color)

            var updated = content.replace(Regex("""android:fillColor="([^"]+)"""")) { match ->
                val current = match.groupValues[1]
                if (current == "@android:color/transparent" || current == "#00000000" || current == "#0000") {
                    match.value
                } else {
                    """android:fillColor="$hexColor""""
                }
            }

            if (updated.contains("android:tint=\"")) {
                updated = updated.replace(Regex("""android:tint="[^"]*""""), """android:tint="$hexColor"""")
            } else if (!updated.contains("android:fillColor=\"")) {
                updated = updated.replaceFirst("<vector", """<vector android:tint="$hexColor"""")
            }

            val tempFile = File(destFilePath + ".tmp")
            tempFile.writeText(updated, Charsets.UTF_8)
            val destFile = File(destFilePath)
            if (destFile.exists()) destFile.delete()
            tempFile.renameTo(destFile)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    @JvmStatic
    fun colorizeSvg(color: Int, srcFilePath: String, destFilePath: String): Boolean {
        return try {
            val file = File(srcFilePath)
            if (!file.exists()) return false
            val content = file.readText(Charsets.UTF_8)
            val hexColor = String.format("#%06X", color and 0x00FFFFFF)

            var updated = content.replace(Regex("""fill="([^"]+)"""")) { match ->
                val current = match.groupValues[1]
                if (current == "none" || current == "transparent") {
                    match.value
                } else {
                    """fill="$hexColor""""
                }
            }

            updated = updated.replace(Regex("""fill:\s*#[0-9a-fA-F]{3,8}""")) {
                "fill:$hexColor"
            }

            val tempFile = File(destFilePath + ".tmp")
            tempFile.writeText(updated, Charsets.UTF_8)
            val destFile = File(destFilePath)
            if (destFile.exists()) destFile.delete()
            tempFile.renameTo(destFile)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun invertVectorXml(srcFilePath: String, destFilePath: String): Boolean {
        return try {
            val file = File(srcFilePath)
            if (!file.exists()) return false
            val content = file.readText(Charsets.UTF_8)

            val updated = content.replace(Regex("""android:fillColor="#([0-9a-fA-F]{6,8})"""")) { match ->
                val hex = match.groupValues[1]
                val colorVal = hex.toLong(16).toInt()
                val a = if (hex.length == 8) (colorVal ushr 24) and 0xFF else 0xFF
                val r = 255 - ((colorVal ushr 16) and 0xFF)
                val g = 255 - ((colorVal ushr 8) and 0xFF)
                val b = 255 - (colorVal and 0xFF)
                val inverted = (a shl 24) or (r shl 16) or (g shl 8) or b
                """android:fillColor="${String.format("#%08X", inverted)}""""
            }

            val tempFile = File(destFilePath + ".tmp")
            tempFile.writeText(updated, Charsets.UTF_8)
            val destFile = File(destFilePath)
            if (destFile.exists()) destFile.delete()
            tempFile.renameTo(destFile)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}