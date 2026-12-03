package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

interface PlatformMediaExtractor {
    val platform: UrlPlatform

    fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate>
}
