package com.fieldvisittracker.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** Copies external/camera content into app-private storage so saved visits never depend on temporary URIs. */
class VisitPhotoStore(private val context: Context) {
    private val photoDirectory: File get() = File(context.filesDir, "shop-photos").apply { mkdirs() }

    fun createCameraFile(): File = File(context.cacheDir, "shop-camera-${UUID.randomUUID()}.jpg")

    fun cameraUri(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun persistCameraFile(tempFile: File): String? = runCatching {
        require(tempFile.exists() && tempFile.length() > 0)
        require(isImage(tempFile))
        val saved = File(photoDirectory, "${UUID.randomUUID()}.jpg")
        tempFile.copyTo(saved, overwrite = false)
        tempFile.delete()
        saved.absolutePath
    }.onFailure { tempFile.delete() }.getOrNull()

    fun delete(path: String?) {
        if (path != null) runCatching { File(path).delete() }
    }

    private fun isImage(file: File): Boolean {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth > 0 && options.outHeight > 0
    }
}
