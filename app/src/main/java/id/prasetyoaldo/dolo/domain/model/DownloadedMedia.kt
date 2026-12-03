package id.prasetyoaldo.dolo.domain.model

data class DownloadedMedia(
    val id: String,
    val displayName: String,
    val sourceHost: String?,
    val mediaType: MediaType,
    val mimeType: String?,
    val contentUri: String,
    val sizeBytes: Long?,
    val createdAtEpochMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "ID media tidak boleh kosong." }
        require(displayName.isNotBlank()) { "Nama media tidak boleh kosong." }
        require(
            sourceHost == null ||
                (sourceHost.isNotBlank() && !sourceHost.contains("://") && !sourceHost.contains('/')),
        ) { "Source host harus berupa host tanpa skema atau path." }
        require(mimeType == null || mimeType.isNotBlank()) { "MIME type tidak boleh kosong." }
        require(contentUri.isNotBlank()) { "Content URI tidak boleh kosong." }
        require(sizeBytes == null || sizeBytes >= 0) { "Ukuran media tidak boleh negatif." }
        require(createdAtEpochMillis >= 0) { "Waktu pembuatan tidak boleh negatif." }
    }
}
