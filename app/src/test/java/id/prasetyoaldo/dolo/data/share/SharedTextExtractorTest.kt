package id.prasetyoaldo.dolo.data.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.data.url.SharedTextExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedTextExtractorTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun extractsPlainTextFromSendIntent() {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "  https://www.tiktok.com/@dolo/video/123  ")

        assertEquals(
            "https://www.tiktok.com/@dolo/video/123",
            SharedTextExtractor.extractText(context, intent),
        )
    }

    @Test
    fun fallsBackToClipDataWhenExtraTextIsMissing() {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
        intent.clipData = ClipData.newPlainText("tautan", "https://youtu.be/abc")

        assertEquals(
            "https://youtu.be/abc",
            SharedTextExtractor.extractText(context, intent),
        )
    }

    @Test
    fun rejectsNonSendAndNonTextIntents() {
        val viewIntent = Intent(Intent.ACTION_VIEW)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "https://youtu.be/abc")
        val imageIntent = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_TEXT, "https://youtu.be/abc")

        assertNull(SharedTextExtractor.extractText(context, null))
        assertNull(SharedTextExtractor.extractText(context, viewIntent))
        assertNull(SharedTextExtractor.extractText(context, imageIntent))
    }

    @Test
    fun consumesSharedPayloadOnce() {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "https://youtu.be/abc")
        intent.clipData = ClipData.newPlainText("tautan", "https://youtu.be/abc")

        SharedTextExtractor.consume(intent)

        assertNull(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        assertNull(intent.clipData)
        assertNull(SharedTextExtractor.extractText(context, intent))
    }
}
