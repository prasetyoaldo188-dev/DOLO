package id.prasetyoaldo.dolo.data.url

import android.content.Context
import android.content.Intent

object SharedTextExtractor {
    private const val PLAIN_TEXT_MIME_TYPE = "text/plain"

    fun extractText(context: Context, intent: Intent?): String? {
        if (intent == null || intent.action != Intent.ACTION_SEND) {
            return null
        }
        val mimeType = intent.type?.substringBefore(';')?.trim()
        if (!PLAIN_TEXT_MIME_TYPE.equals(mimeType, ignoreCase = true)) {
            return null
        }

        val directText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (directText != null) {
            return directText
        }

        val clip = intent.clipData
        if (clip == null || clip.itemCount == 0) {
            return null
        }
        return clip.getItemAt(0)
            .coerceToText(context)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun consume(intent: Intent?) {
        intent ?: return
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.removeExtra(Intent.EXTRA_HTML_TEXT)
        intent.clipData = null
    }
}
