package id.my.mediaro.data.scraper.adapter

import id.my.mediaro.data.scraper.parser.HtmlMetadataParser
import id.my.mediaro.domain.model.UrlPlatform
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlatformScraperRegistryTest {
    private val registry = PlatformScraperRegistry(HtmlMetadataParser())

    @Test
    fun readsTikTokSpecificElements() {
        val metadata = scrape("tiktok", UrlPlatform.TIKTOK, "https://www.tiktok.com/@mediaro/video/1")

        assertEquals("Video pendek dari MediaRo", metadata.title)
        assertEquals("@mediaro", metadata.author)
    }

    @Test
    fun readsInstagramFallbacks() {
        val metadata = scrape("instagram", UrlPlatform.INSTAGRAM, "https://www.instagram.com/p/abc/")

        assertEquals("Postingan Instagram MediaRo", metadata.title)
        assertEquals("Deskripsi postingan Instagram.", metadata.description)
        assertEquals("@mediaro", metadata.author)
        assertTrue(metadata.previewImageUrl!!.contains("instagram.jpg"))
    }

    @Test
    fun readsFacebookFallbacks() {
        val metadata = scrape("facebook", UrlPlatform.FACEBOOK, "https://www.facebook.com/watch/?v=1")

        assertEquals("Video Facebook MediaRo", metadata.title)
        assertEquals("Deskripsi video Facebook.", metadata.description)
        assertEquals("MediaRo Facebook", metadata.author)
    }

    @Test
    fun readsYouTubeMicrodata() {
        val metadata = scrape(
            "youtube",
            UrlPlatform.YOUTUBE,
            "https://www.youtube.com/watch?v=abc123",
        )

        assertEquals("Video YouTube MediaRo", metadata.title)
        assertEquals("Deskripsi video YouTube.", metadata.description)
        assertTrue(metadata.previewImageUrl!!.contains("youtube.jpg"))
    }

    @Test
    fun readsPinterestTwitterCard() {
        val metadata = scrape(
            "pinterest",
            UrlPlatform.PINTEREST,
            "https://www.pinterest.com/pin/1/",
        )

        assertEquals("Pin Pinterest MediaRo", metadata.title)
        assertEquals("@mediaro", metadata.author)
    }

    @Test
    fun readsXTwitterCard() {
        val metadata = scrape("x", UrlPlatform.X, "https://x.com/mediaro/status/1")

        assertEquals("Postingan X MediaRo", metadata.title)
        assertEquals("@mediaro", metadata.author)
    }

    @Test
    fun readsRedditSpecificElements() {
        val metadata = scrape(
            "reddit",
            UrlPlatform.REDDIT,
            "https://www.reddit.com/r/mediaro/comments/1/post/",
        )

        assertEquals("Postingan Reddit MediaRo", metadata.title)
        assertEquals("mediaro", metadata.author)
        assertEquals("Deskripsi postingan Reddit.", metadata.description)
    }

    @Test
    fun usesGenericScraperWhenPlatformIsMissing() {
        val metadata = registry.scraperFor(null).scrape(
            fixture("generic"),
            "https://www.youtube.com/watch?v=abc123".toHttpUrl(),
        )

        assertEquals("Judul Open Graph", metadata.title)
    }

    private fun scrape(
        fixtureName: String,
        platform: UrlPlatform,
        baseUrl: String,
    ) = registry.scraperFor(platform).scrape(fixture(fixtureName), baseUrl.toHttpUrl())

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("scraper/$name.html")) {
            "Fixture scraper/$name.html tidak ditemukan."
        }.readText()
}
