package id.prasetyoaldo.dolo.data.download.crypto

data class EncryptedUrl(
    val ciphertext: String,
    val iv: String,
    val version: Int,
)

interface UrlCipher {
    fun encrypt(plaintext: String): EncryptedUrl

    fun decrypt(ciphertext: String, iv: String, version: Int): String
}
