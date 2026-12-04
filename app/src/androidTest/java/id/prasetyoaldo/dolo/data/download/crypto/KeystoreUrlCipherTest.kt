package id.prasetyoaldo.dolo.data.download.crypto

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.security.KeyStore
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeystoreUrlCipherTest {
    private val alias = "dolo-test-${UUID.randomUUID()}"
    private val cipher = KeystoreUrlCipher(alias)

    @After
    fun tearDown() {
        runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
        }
    }

    @Test
    fun encryptsAndDecryptsWithAndroidKeystore() {
        val source = "https://cdn.example.com/video.mp4?token=rahasia"

        val encrypted = cipher.encrypt(source)
        val decrypted = cipher.decrypt(encrypted.ciphertext, encrypted.iv, encrypted.version)

        assertEquals(source, decrypted)
        assertEquals(1, encrypted.version)
    }

    @Test
    fun rejectsUnsupportedEncryptionVersion() {
        val encrypted = cipher.encrypt("https://cdn.example.com/video.mp4")

        assertThrows(IllegalArgumentException::class.java) {
            cipher.decrypt(encrypted.ciphertext, encrypted.iv, encrypted.version + 1)
        }
    }
}
