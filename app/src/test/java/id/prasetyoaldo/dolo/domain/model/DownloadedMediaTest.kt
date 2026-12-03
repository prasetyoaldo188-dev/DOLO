package id.prasetyoaldo.dolo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadedMediaTest {

    private fun media(
        id: String = "media-1",
        displayName: String = "Video contoh",
        sourceHost: String? = "example.com",
        mediaType: MediaType = MediaType.VIDEO,
        mimeType: String? = "video/mp4",
        contentUri: String = "content://media/external/video/media/1",
        sizeBytes: Long? = 1024L,
        createdAtEpochMillis: Long = 1L,
    ) = DownloadedMedia(
        id = id,
        displayName = displayName,
        sourceHost = sourceHost,
        mediaType = mediaType,
        mimeType = mimeType,
        contentUri = contentUri,
        sizeBytes = sizeBytes,
        createdAtEpochMillis = createdAtEpochMillis,
    )

    @Test
    fun validMetadataIsAccepted() {
        assertEquals("media-1", media().id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankIdIsRejected() {
        media(id = " ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankDisplayNameIsRejected() {
        media(displayName = "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun sourceHostWithSchemeIsRejected() {
        media(sourceHost = "https://example.com")
    }

    @Test(expected = IllegalArgumentException::class)
    fun sourceHostWithPathIsRejected() {
        media(sourceHost = "example.com/path")
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankMimeTypeIsRejected() {
        media(mimeType = "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankContentUriIsRejected() {
        media(contentUri = "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedContentUriIsRejected() {
        media(contentUri = "not a uri")
    }

    @Test(expected = IllegalArgumentException::class)
    fun contentUriWithoutSchemeIsRejected() {
        media(contentUri = "media/external/video/media/1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonContentSchemeIsRejected() {
        media(contentUri = "https://example.com/video.mp4")
    }

    @Test(expected = IllegalArgumentException::class)
    fun contentUriWithoutAuthorityIsRejected() {
        media(contentUri = "content:/media/external/video/media/1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeSizeIsRejected() {
        media(sizeBytes = -1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeTimestampIsRejected() {
        media(createdAtEpochMillis = -1L)
    }
}
