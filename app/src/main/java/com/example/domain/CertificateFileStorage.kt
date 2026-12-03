package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class StoredCertificateFile(
    val localFilePath: String,
    val fileName: String,
    val mimeType: String
)

object CertificateFileStorage {

    suspend fun copyUriToAppStorage(
        context: Context,
        sourceUri: Uri,
        subDir: String = "student_certificates",
        defaultPrefix: String = "certificate"
    ): Result<StoredCertificateFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(sourceUri) ?: "application/octet-stream"
                val originalName = queryDisplayName(context, sourceUri)
                    ?: "${defaultPrefix}_${System.currentTimeMillis()}"
                val sanitized = originalName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val dir = File(context.filesDir, subDir).apply { mkdirs() }
                val destFile = File(dir, "${System.currentTimeMillis()}_$sanitized")

                resolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected file.")

                StoredCertificateFile(
                    localFilePath = destFile.absolutePath,
                    fileName = originalName,
                    mimeType = mimeType
                )
            }
        }

    suspend fun copyMarkSheetUriToAppStorage(
        context: Context,
        sourceUri: Uri
    ): Result<StoredCertificateFile> = copyUriToAppStorage(
        context = context,
        sourceUri = sourceUri,
        subDir = "student_marksheets",
        defaultPrefix = "marksheet"
    )

    suspend fun copyStudyMaterialUriToAppStorage(
        context: Context,
        sourceUri: Uri
    ): Result<StoredCertificateFile> = copyUriToAppStorage(
        context = context,
        sourceUri = sourceUri,
        subDir = "study_materials",
        defaultPrefix = "study_note"
    )

    suspend fun copyAssignmentFileUriToAppStorage(
        context: Context,
        sourceUri: Uri
    ): Result<StoredCertificateFile> = copyUriToAppStorage(
        context = context,
        sourceUri = sourceUri,
        subDir = "assignment_files",
        defaultPrefix = "assignment"
    )

    fun loadThumbnailBitmap(localFilePath: String, maxDimPx: Int = 720): Bitmap? {
        if (localFilePath.isBlank()) return null
        val file = File(localFilePath)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return null
            var sampleSize = 1
            while (width / sampleSize > maxDimPx || height / sampleSize > maxDimPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }

    fun openStoredFile(context: Context, localFilePath: String, mimeType: String): Result<Unit> =
        runCatching {
            val file = File(localFilePath)
            require(file.exists()) { "Certificate file not found on device." }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Open Certificate"))
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
