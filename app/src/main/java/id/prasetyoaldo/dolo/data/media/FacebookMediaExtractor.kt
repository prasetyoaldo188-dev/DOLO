package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class FacebookMediaExtractor : PlatformMediaExtractor {
    override val platform: UrlPlatform = UrlPlatform.FACEBOOK

    override fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate> = emptyList()
}
