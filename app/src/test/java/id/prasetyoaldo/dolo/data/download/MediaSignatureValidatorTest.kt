package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaSignatureValidatorTest {
    private val validator = MediaSignatureValidator()

    @Test
    fun detectsIsoBaseMedia() {
        val bytes = ByteArray(16)
        "ftyp".toByteArray(Charsets.ISO_8859_1).copyInto(bytes, 4)
        "isom".toByteArray(Charsets.ISO_8859_1).copyInto(bytes, 8)

        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(bytes, MediaFormat.MP4, MediaType.VIDEO),
        )
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(bytes, MediaFormat.M4A, MediaType.AUDIO),
        )
    }

    @Test
    fun detectsCommonImageSignatures() {
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(
                byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00),
                MediaFormat.JPEG,
                MediaType.IMAGE,
            ),
        )
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(
                byteArrayOf(
                    0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                ),
                MediaFormat.PNG,
                MediaType.IMAGE,
            ),
        )
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate("GIF89a".toByteArray(), MediaFormat.GIF, MediaType.IMAGE),
        )
    }

    @Test
    fun detectsAudioSignatures() {
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate("ID3".toByteArray(), MediaFormat.MP3, MediaType.AUDIO),
        )
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate("OggS".toByteArray(), MediaFormat.OGG, MediaType.AUDIO),
        )
        val wav = ByteArray(12)
        "RIFF".toByteArray(Charsets.ISO_8859_1).copyInto(wav, 0)
        "WAVE".toByteArray(Charsets.ISO_8859_1).copyInto(wav, 8)
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(wav, MediaFormat.WAV, MediaType.AUDIO),
        )
    }

    @Test
    fun detectsWebmSignature() {
        assertEquals(
            MediaSignatureResult.VALID,
            validator.validate(
                byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()),
                MediaFormat.WEBM,
                MediaType.VIDEO,
            ),
        )
    }

    @Test
    fun rejectsTextResponse() {
        assertEquals(
            MediaSignatureResult.TEXT_RESPONSE,
            validator.validate(
                "<!DOCTYPE html><html>".toByteArray(),
                MediaFormat.MP4,
                MediaType.VIDEO,
            ),
        )
    }

    @Test
    fun rejectsEmptyAndMismatchedPayloads() {
        assertEquals(
            MediaSignatureResult.EMPTY,
            validator.validate(ByteArray(0), MediaFormat.MP4, MediaType.VIDEO),
        )
        assertEquals(
            MediaSignatureResult.MISMATCH,
            validator.validate(byteArrayOf(0x00, 0x01, 0x02), MediaFormat.PNG, MediaType.IMAGE),
        )
    }
}
