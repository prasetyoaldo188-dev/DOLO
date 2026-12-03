package id.prasetyoaldo.dolo.data.scraper.parser

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HtmlMetadataParserTest {
    private val parser = HtmlMetadataParser()
    private val youtubeUrl = "https://www.youtube.com/watch?v=abc123".toHttpUrl()

    @Test
    fun appliesOpenGraphPriorityAndSanitizesUrls() {
        val metadata = parser.parse(fixture("generic"), youtubeUrl)

        assertEquals("Judul Open Graph", metadata.title)
        assertEquals("Deskripsi Open Graph", metadata.description)
        assertEquals("DOLO Test", metadata.siteName)
        assertEquals("Penulis Contoh", metadata.author)
        assertEquals("https://www.youtube.com/watch?v=abc123", metadata.canonicalUrl)
        assertEquals("https://cdn.example.com/gambar.jpg", metadata.previewImageUrl)
    }

    @Test
    fun readsJsonLdFallbacks() {
        val metadata = parser.parse(fixture("jsonld"), youtubeUrl)

        assertEquals("Judul dari JSON-LD", metadata.title)
        assertEquals("Deskripsi dari JSON-LD.", metadata.description)
        assertEquals("Penulis JSON-LD", metadata.author)
        assertEquals("Penerbit JSON-LD", metadata.siteName)
        assertEquals("https://cdn.example.com/jsonld.jpg", metadata.previewImageUrl)
        assertEquals("https://www.youtube.com/watch?v=jsonld", metadata.canonicalUrl)
    }

    @Test
    fun rejectsUnsafeMetadataUrls() {
        val metadata = parser.parse(fixture("unsafe-metadata"), youtubeUrl)

        assertEquals("Tautan metadata tidak aman", metadata.title)
        assertNull(metadata.canonicalUrl)
        assertNull(metadata.previewImageUrl)
    }

    @Test
    fun keepsFirstDuplicateMetadataDeterministic() {
        val html = """
            <html><head>
              <meta property="og:title" content="Pertama">
              <meta property="og:title" content="Kedua">
              <meta property="og:description" content="Deskripsi pertama">
              <meta property="og:description" content="Deskripsi kedua">
            </head></html>
        """.trimIndent()

        val metadata = parser.parse(html, youtubeUrl)

        assertEquals("Pertama", metadata.title)
        assertEquals("Deskripsi pertama", metadata.description)
    }

    @Test
    fun resolvesRelativePreviewImageAgainstThePage() {
        val html = """
            <html><head>
              <title>Halaman</title>
              <meta property="og:image" content="/gambar.jpg">
            </head></html>
        """.trimIndent()

        val metadata = parser.parse(html, youtubeUrl)

        assertEquals("https://www.youtube.com/gambar.jpg", metadata.previewImageUrl)
    }

    @Test
    fun truncatesOversizedTextFields() {
        val html = """
            <html><head>
              <meta property="og:title" content="${"a".repeat(600)}">
              <meta property="og:description" content="${"b".repeat(6_000)}">
              <meta name="author" content="${"c".repeat(400)}">
            </head></html>
        """.trimIndent()

        val metadata = parser.parse(html, youtubeUrl)

        assertEquals(500, metadata.title?.length)
        assertEquals(5_000, metadata.description?.length)
        assertEquals(300, metadata.author?.length)
    }

    @Test
    fun ignoresNonHtmlMetadataAndKeepsTitle() {
        val html = """
            <html><head>
              <meta property="og:title" content="Judul aman">
              <meta property="og:image" content="data:image/png;base64,AAAA">
              <link rel="canonical" href="file:///etc/passwd">
            </head><body><script>alert("x")</script></body></html>
        """.trimIndent()

        val metadata = parser.parse(html, youtubeUrl)

        assertEquals("Judul aman", metadata.title)
        assertNull(metadata.previewImageUrl)
        assertNull(metadata.canonicalUrl)
        assertTrue(metadata.hasAnyMetadata)
    }

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("scraper/$name.html")) {
            "Fixture scraper/$name.html tidak ditemukan."
        }.readText()
}
