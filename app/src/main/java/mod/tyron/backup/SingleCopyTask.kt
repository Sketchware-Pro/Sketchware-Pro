package mod.tyron.backup

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

class SingleCopyTask(private val context: Context, private val callback: CallBackTask) {

    interface CallBackTask {
        fun onCopyPreExecute()
        fun onCopyProgressUpdate(progress: Int)
        fun onCopyPostExecute(path: String, success: Boolean, error: String)
    }

    fun copyFile(uri: Uri) {
        CoroutineScope(Dispatchers.Main).launch {
            callback.onCopyPreExecute()
            val result = withContext(Dispatchers.IO) {
                copyFileInBackground(uri)
            }
            callback.onCopyPostExecute(result.first, result.second, result.third)
        }
    }

    @SuppressLint("Range")
    private suspend fun copyFileInBackground(uri: Uri): Triple<String, Boolean, String> {
        var pathPlusName = ""
        var errorReason = ""
        var success = false

        try {
            val folder = context.cacheDir
            val size: Long = when (uri.scheme) {
                "content" -> {
                    val returnCursor: Cursor? = context.contentResolver.query(uri, null, null, null, null)
                    returnCursor?.use {
                        if (it.moveToFirst()) {
                            val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIndex != -1 && !it.isNull(sizeIndex)) it.getLong(sizeIndex) else -1L
                        } else -1L
                    } ?: -1L
                }
                "file" -> uri.path?.let { File(it).length() } ?: -1L
                else -> -1L
            }

            if (size == 0L) throw IOException("Empty file (size = 0)")

            val file = File(folder, getFileName(uri))
            pathPlusName = file.absolutePath

            val inputStream: InputStream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to open input stream for $uri")
            inputStream.use { input ->
                BufferedInputStream(input).use { bis ->
                    FileOutputStream(file).use { fos ->
                        val data = ByteArray(1024)
                        var total: Long = 0
                        var count: Int
                        var lastProgress = -1
                        while (bis.read(data).also { count = it } != -1) {
                            total += count
                            if (size != -1L) {
                                val progress = (total * 100 / size).toInt()
                                if (progress != lastProgress) {
                                    lastProgress = progress
                                    withContext(Dispatchers.Main) {
                                        callback.onCopyProgressUpdate(progress)
                                    }
                                }
                            }
                            fos.write(data, 0, count)
                        }
                        fos.flush()
                    }
                }
            }
            success = true
        } catch (e: IOException) {
            errorReason = e.message ?: "Unknown error"
        }

        return Triple(pathPlusName, success, errorReason)
    }

    @SuppressLint("Range")
    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    result = it.getString(it.getColumnIndex(OpenableColumns.DISPLAY_NAME))
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        val sanitized = File(result ?: "unknown").name
        return if (sanitized.isEmpty() || sanitized == "." || sanitized == "..") "unknown" else sanitized
    }
}
