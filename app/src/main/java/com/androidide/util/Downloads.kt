package com.androidide.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.InputStream

object Downloads {

    fun save(context: Context, fileName: String, input: InputStream): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeFor(fileName))
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw RuntimeException("Gagal membuat file di folder Download")
            resolver.openOutputStream(uri)?.use { out -> input.copyTo(out) }
                ?: throw RuntimeException("Gagal menulis file")
            "Download/$fileName"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
            val file = File(dir, fileName)
            file.outputStream().use { out -> input.copyTo(out) }
            file.absolutePath
        }
    }

    private fun mimeFor(fileName: String): String = when {
        fileName.endsWith(".apk") -> "application/vnd.android.package-archive"
        fileName.endsWith(".aab") -> "application/octet-stream"
        fileName.endsWith(".zip") -> "application/zip"
        else -> "application/octet-stream"
    }
}
