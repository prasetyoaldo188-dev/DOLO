package id.prasetyoaldo.dolo.data.download.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

class DownloadFileExporter(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    fun export(sourceUri: Uri, targetUri: Uri): Boolean = runCatching {
        val input = resolver.openInputStream(sourceUri) ?: return@runCatching false
        input.use { source ->
            val output = resolver.openOutputStream(targetUri, "w")
                ?: return@runCatching false
            output.use { target -> source.copyTo(target) }
        }
        true
    }.getOrDefault(false)

    fun delete(uri: Uri): Boolean = runCatching {
        if (isFileProviderUri(uri)) {
            deleteFileProviderUri(uri)
        } else {
            resolver.delete(uri, null, null) >= 0
        }
    }.getOrDefault(false)

    private fun isFileProviderUri(uri: Uri): Boolean =
        uri.scheme == "content" && uri.authority == "${appContext.packageName}.fileprovider"

    private fun deleteFileProviderUri(uri: Uri): Boolean {
        val segments = uri.pathSegments
        if (segments.size < 2) return false
        val root = fileProviderRoot(segments.first()) ?: return false
        val relative = segments.drop(1).joinToString(File.separator)
        if (relative.isBlank()) return false
        val canonicalRoot = root.canonicalFile
        val file = File(canonicalRoot, relative).canonicalFile
        if (!file.path.startsWith(canonicalRoot.path + File.separator)) return false
        return !file.exists() || file.delete()
    }

    private fun fileProviderRoot(name: String): File? {
        val external = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?.let { File(it, DIRECTORY_NAME) }
        val internal = File(appContext.filesDir, "Download/$DIRECTORY_NAME")
        return when (name) {
            "dolo_downloads" -> external ?: internal
            "dolo_partials" -> File(external ?: internal, PARTIAL_DIRECTORY)
            "dolo_internal_downloads" -> internal
            "dolo_internal_partials" -> File(internal, PARTIAL_DIRECTORY)
            else -> null
        }
    }

    private companion object {
        const val DIRECTORY_NAME = "DOLO"
        const val PARTIAL_DIRECTORY = ".partial"
    }
}
