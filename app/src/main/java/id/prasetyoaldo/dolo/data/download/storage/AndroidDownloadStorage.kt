package id.prasetyoaldo.dolo.data.download.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import id.prasetyoaldo.dolo.data.download.DownloadFileNameSanitizer
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

class AndroidDownloadStorage internal constructor(
    private val context: Context,
    private val mediaStore: MediaStoreGateway,
) : DownloadStorage {
    constructor(context: Context) : this(
        context = context,
        mediaStore = ContentResolverMediaStoreGateway(context.contentResolver),
    )

    private val fileExporter = DownloadFileExporter(context)

    @Suppress("DEPRECATION")
    override suspend fun availableBytes(): Long {
        val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Environment.getExternalStorageDirectory()
        } else {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        }
        return try {
            StatFs(directory.absolutePath).availableBytes
        } catch (error: RuntimeException) {
            throw IOException("Ruang penyimpanan tidak dapat diperiksa.", error)
        }
    }

    override suspend fun prepare(
        task: DownloadTask,
        proposedDisplayName: String?,
    ): DownloadStorageTarget {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return prepareMediaStore(task, proposedDisplayName)
        }
        return prepareLegacyFile(task, proposedDisplayName)
    }

    override suspend fun openAppend(target: DownloadStorageTarget): OutputStream {
        target.partialPath?.let { path ->
            val file = File(path)
            runCatching { file.parentFile?.mkdirs() }
            return FileOutputStream(file, true)
        }
        val uri = target.destinationUri?.let { value -> Uri.parse(value) }
            ?: throw IOException("Tujuan penyimpanan tidak tersedia.")
        return mediaStore.openOutputStream(uri, "wa")
            ?: throw IOException("Tidak dapat membuka tujuan penyimpanan.")
    }

    override suspend fun readPrefix(target: DownloadStorageTarget, maxBytes: Int): ByteArray {
        val input = target.partialPath?.let { path ->
            File(path).inputStream()
        } ?: target.destinationUri?.let { value -> Uri.parse(value) }?.let { uri ->
            mediaStore.openInputStream(uri)
        } ?: throw IOException("File unduhan tidak ditemukan.")
        return input.use { stream ->
            val buffer = ByteArray(maxBytes)
            var total = 0
            while (total < maxBytes) {
                val read = stream.read(buffer, total, maxBytes - total)
                if (read <= 0) break
                total += read
            }
            buffer.copyOf(total)
        }
    }

    override suspend fun size(target: DownloadStorageTarget): Long {
        target.partialPath?.let { path ->
            return File(path).length().coerceAtLeast(0L)
        }
        val uri = target.destinationUri?.let { value -> Uri.parse(value) } ?: return 0L
        return mediaStore.openFileDescriptorSize(uri)
            ?: mediaStore.querySize(uri)
            ?: 0L
    }

    override suspend fun finalize(
        target: DownloadStorageTarget,
        task: DownloadTask,
        sizeBytes: Long,
    ): StoredDownload {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return finalizeMediaStore(target, sizeBytes)
        }
        return finalizeLegacyFile(target, task, sizeBytes)
    }

    override suspend fun delete(target: DownloadStorageTarget) {
        target.partialPath?.let { path ->
            runCatching { File(path).delete() }
        }
        target.destinationUri?.let { value -> Uri.parse(value) }?.let { uri ->
            if (uri.authority == "${context.packageName}.fileprovider") {
                fileExporter.delete(uri)
            } else {
                runCatching { mediaStore.delete(uri) }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun prepareMediaStore(
        task: DownloadTask,
        proposedDisplayName: String?,
    ): DownloadStorageTarget {
        val existingUri = task.destinationUri
            ?.takeIf { task.partialPath == null }
            ?.let { value -> Uri.parse(value) }
        if (existingUri != null) {
            val existingSize = mediaStore.querySize(existingUri)
            if (existingSize != null) {
                return DownloadStorageTarget(
                    destinationUri = existingUri.toString(),
                    partialPath = null,
                    displayName = task.displayName,
                    existingBytes = existingSize,
                )
            }
        }

        val baseName = DownloadFileNameSanitizer.sanitize(
            rawName = proposedDisplayName ?: task.displayName,
            fallbackBase = task.displayName,
            format = task.format,
        )
        val uniqueName = uniqueMediaStoreName(baseName)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, uniqueName)
            put(MediaStore.Downloads.MIME_TYPE, mimeTypeFor(task))
            put(MediaStore.Downloads.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = mediaStore.insert(values)
            ?: throw IOException("Tidak dapat membuat file unduhan.")
        return DownloadStorageTarget(
            destinationUri = uri.toString(),
            partialPath = null,
            displayName = uniqueName,
            existingBytes = 0L,
        )
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun finalizeMediaStore(
        target: DownloadStorageTarget,
        sizeBytes: Long,
    ): StoredDownload {
        val uri = target.destinationUri?.let { value -> Uri.parse(value) }
            ?: throw IOException("URI unduhan tidak tersedia.")
        if (sizeBytes <= 0L) {
            runCatching { mediaStore.delete(uri) }
            throw IOException("Ukuran file unduhan tidak valid.")
        }
        val verifiedSize = try {
            verifyMediaStoreSize(uri)
        } catch (error: IOException) {
            runCatching { mediaStore.delete(uri) }
            throw error
        }
        if (verifiedSize != sizeBytes) {
            runCatching { mediaStore.delete(uri) }
            throw IOException("Ukuran file unduhan tidak cocok setelah disimpan.")
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.IS_PENDING, 0)
        }
        val updated = try {
            mediaStore.update(uri, values)
        } catch (error: Exception) {
            runCatching { mediaStore.delete(uri) }
            throw if (error is IOException) {
                error
            } else {
                IOException("Tidak dapat menyelesaikan file unduhan.", error)
            }
        }
        if (updated <= 0) {
            runCatching { mediaStore.delete(uri) }
            throw IOException("Tidak dapat menyelesaikan file unduhan.")
        }
        return StoredDownload(
            contentUri = uri.toString(),
            displayName = target.displayName,
            sizeBytes = verifiedSize,
        )
    }

    private fun verifyMediaStoreSize(uri: Uri): Long {
        val descriptorSize = try {
            mediaStore.openFileDescriptorSize(uri)
        } catch (error: Exception) {
            null
        }
        val metadataSize = try {
            mediaStore.querySize(uri)
        } catch (error: Exception) {
            null
        }
        if (descriptorSize != null && metadataSize != null && descriptorSize != metadataSize) {
            throw IOException("Ukuran file unduhan tidak konsisten.")
        }
        val resolvedSize = descriptorSize
            ?: metadataSize
            ?: try {
                countStreamBytes(uri)
            } catch (error: Exception) {
                null
            }
        if (resolvedSize == null || resolvedSize <= 0L) {
            throw IOException("Ukuran file unduhan tidak dapat diverifikasi.")
        }
        return resolvedSize
    }

    private fun countStreamBytes(uri: Uri): Long? {
        val input = mediaStore.openInputStream(uri) ?: return null
        return input.use { stream ->
            val buffer = ByteArray(COUNT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                if (read == 0) continue
                if (total > Long.MAX_VALUE - read.toLong()) {
                    throw IOException("Ukuran file unduhan tidak valid.")
                }
                total += read.toLong()
            }
            total
        }
    }

    private fun prepareLegacyFile(
        task: DownloadTask,
        proposedDisplayName: String?,
    ): DownloadStorageTarget {
        val existingPartial = task.partialPath?.let(::File)
        if (existingPartial != null && existingPartial.exists()) {
            return DownloadStorageTarget(
                destinationUri = null,
                partialPath = existingPartial.absolutePath,
                displayName = task.displayName,
                existingBytes = existingPartial.length().coerceAtLeast(0L),
            )
        }

        val directory = downloadDirectory()
        val partialDirectory = File(directory, PARTIAL_DIRECTORY)
        runCatching { partialDirectory.mkdirs() }
        val baseName = DownloadFileNameSanitizer.sanitize(
            rawName = proposedDisplayName ?: task.displayName,
            fallbackBase = task.displayName,
            format = task.format,
        )
        val uniqueName = uniqueFileName(directory, baseName)
        val partial = File(partialDirectory, "${task.id}.part")
        runCatching { partial.parentFile?.mkdirs() }
        if (!partial.exists() && !partial.createNewFile()) {
            throw IOException("Tidak dapat membuat file sementara.")
        }
        return DownloadStorageTarget(
            destinationUri = null,
            partialPath = partial.absolutePath,
            displayName = uniqueName,
            existingBytes = partial.length().coerceAtLeast(0L),
        )
    }

    private fun finalizeLegacyFile(
        target: DownloadStorageTarget,
        task: DownloadTask,
        sizeBytes: Long,
    ): StoredDownload {
        val partialPath = target.partialPath
            ?: throw IOException("File sementara tidak tersedia.")
        val partial = File(partialPath)
        if (!partial.exists()) throw IOException("File sementara tidak ditemukan.")
        val directory = downloadDirectory()
        runCatching { directory.mkdirs() }
        val finalFile = uniqueFile(directory, target.displayName)
        try {
            if (!partial.renameTo(finalFile)) {
                partial.inputStream().use { input ->
                    finalFile.outputStream().use { output -> input.copyTo(output) }
                }
                runCatching { partial.delete() }
            }
        } catch (error: IOException) {
            runCatching { finalFile.delete() }
            throw error
        }
        val finalSize = finalFile.length()
        if (finalSize <= 0L || finalSize != sizeBytes) {
            runCatching { finalFile.delete() }
            throw IOException("Ukuran file unduhan tidak cocok setelah disimpan.")
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            finalFile,
        )
        return StoredDownload(
            contentUri = uri.toString(),
            displayName = finalFile.name,
            sizeBytes = finalSize,
        )
    }

    private fun downloadDirectory(): File {
        val external = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        return if (external != null) {
            File(external, DIRECTORY_NAME)
        } else {
            File(context.filesDir, "Download/$DIRECTORY_NAME")
        }
    }

    private fun uniqueFileName(directory: File, requestedName: String): String {
        if (!File(directory, requestedName).exists()) return requestedName
        return numberedName(requestedName) { candidate ->
            !File(directory, candidate).exists()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun uniqueMediaStoreName(requestedName: String): String {
        if (!mediaStore.nameExists(requestedName, RELATIVE_PATH)) return requestedName
        return numberedName(requestedName) { candidate ->
            !mediaStore.nameExists(candidate, RELATIVE_PATH)
        }
    }

    private fun numberedName(requestedName: String, available: (String) -> Boolean): String {
        val dot = requestedName.lastIndexOf('.')
        val base = if (dot > 0) requestedName.substring(0, dot) else requestedName
        val extension = if (dot > 0) requestedName.substring(dot) else ""
        for (index in 1..MAX_COLLISION_ATTEMPTS) {
            val candidate = "$base ($index)$extension"
            if (available(candidate)) return candidate
        }
        return "$base-${System.currentTimeMillis()}$extension"
    }

    private fun uniqueFile(directory: File, requestedName: String): File {
        var candidate = File(directory, requestedName)
        if (!candidate.exists()) return candidate
        val dot = requestedName.lastIndexOf('.')
        val base = if (dot > 0) requestedName.substring(0, dot) else requestedName
        val extension = if (dot > 0) requestedName.substring(dot) else ""
        for (index in 1..MAX_COLLISION_ATTEMPTS) {
            candidate = File(directory, "$base ($index)$extension")
            if (!candidate.exists()) return candidate
        }
        return File(directory, "$base-${System.currentTimeMillis()}$extension")
    }

    private fun mimeTypeFor(task: DownloadTask): String =
        task.mimeType?.takeIf { it.isNotBlank() } ?: when (task.format) {
            MediaFormat.MP4 -> "video/mp4"
            MediaFormat.WEBM -> "video/webm"
            MediaFormat.MOV -> "video/quicktime"
            MediaFormat.MP3 -> "audio/mpeg"
            MediaFormat.AAC -> "audio/aac"
            MediaFormat.OGG -> "audio/ogg"
            MediaFormat.OPUS -> "audio/opus"
            MediaFormat.WAV -> "audio/wav"
            MediaFormat.FLAC -> "audio/flac"
            MediaFormat.JPEG -> "image/jpeg"
            MediaFormat.PNG -> "image/png"
            MediaFormat.WEBP -> "image/webp"
            MediaFormat.GIF -> "image/gif"
            MediaFormat.AVIF -> "image/avif"
            MediaFormat.HEIC -> "image/heic"
            else -> "application/octet-stream"
        }

    private companion object {
        const val RELATIVE_PATH = "Download/DOLO/"
        const val DIRECTORY_NAME = "DOLO"
        const val PARTIAL_DIRECTORY = ".partial"
        const val MAX_COLLISION_ATTEMPTS = 99
        const val COUNT_BUFFER_SIZE = 64 * 1024
    }
}
