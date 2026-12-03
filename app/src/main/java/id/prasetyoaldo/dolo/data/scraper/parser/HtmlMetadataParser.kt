package id.prasetyoaldo.dolo.data.scraper.parser

import id.prasetyoaldo.dolo.data.url.UrlSafety
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import java.util.Locale
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class HtmlMetadataParser {
    fun parse(html: String, baseUrl: HttpUrl): ScraperMetadata =
        extract(parseDocument(html, baseUrl), baseUrl)

    fun parseDocument(html: String, baseUrl: HttpUrl): Document =
        Jsoup.parse(html, baseUrl.toString())

    fun extract(document: Document, baseUrl: HttpUrl): ScraperMetadata {
        val jsonLd = readJsonLd(document, baseUrl)
        val canonical = linkCanonical(document)
            ?: metaContent(document, "property", "og:url")
            ?: jsonLd.url

        return sanitize(
            ScraperMetadata(
                title = firstNonBlank(
                    metaContent(document, "property", "og:title"),
                    metaContent(document, "name", "twitter:title"),
                    document.title(),
                    jsonLd.title,
                ),
                description = firstNonBlank(
                    metaContent(document, "property", "og:description"),
                    metaContent(document, "name", "twitter:description"),
                    metaContent(document, "name", "description"),
                    jsonLd.description,
                ),
                siteName = firstNonBlank(
                    metaContent(document, "property", "og:site_name"),
                    metaContent(document, "name", "twitter:site"),
                    jsonLd.siteName,
                ),
                author = firstNonBlank(
                    metaContent(document, "name", "author"),
                    metaContent(document, "property", "article:author"),
                    metaContent(document, "name", "twitter:creator"),
                    jsonLd.author,
                ),
                canonicalUrl = UrlSafety.resolveMetadataUrl(
                    candidate = canonical,
                    baseUrl = baseUrl,
                    requireCatalogHost = true,
                ),
                previewImageUrl = UrlSafety.resolveMetadataUrl(
                    candidate = firstNonBlank(
                        metaContent(document, "property", "og:image"),
                        metaContent(document, "property", "og:image:url"),
                        metaContent(document, "name", "twitter:image"),
                        metaContent(document, "name", "twitter:image:src"),
                        jsonLd.image,
                    ),
                    baseUrl = baseUrl,
                    requireCatalogHost = false,
                ),
            ),
        )
    }

    fun sanitize(metadata: ScraperMetadata): ScraperMetadata = metadata.copy(
        title = sanitizeText(metadata.title, MAX_TITLE_LENGTH),
        description = sanitizeText(metadata.description, MAX_DESCRIPTION_LENGTH),
        siteName = sanitizeText(metadata.siteName, MAX_SITE_NAME_LENGTH),
        author = sanitizeText(metadata.author, MAX_AUTHOR_LENGTH),
        canonicalUrl = sanitizeUrl(metadata.canonicalUrl),
        previewImageUrl = sanitizeUrl(metadata.previewImageUrl),
    )

    fun metaContent(document: Document, attribute: String, value: String): String? =
        document.select("meta").firstOrNull { element ->
            element.attr(attribute).equals(value, ignoreCase = true)
        }?.attr("content")?.takeIf { it.isNotBlank() }

    fun firstText(document: Document, selector: String): String? =
        document.selectFirst(selector)?.text()?.takeIf { it.isNotBlank() }

    fun firstAttr(document: Document, selector: String, attribute: String): String? =
        document.selectFirst(selector)?.attr(attribute)?.takeIf { it.isNotBlank() }

    private fun linkCanonical(document: Document): String? =
        document.select("link").firstOrNull { element ->
            element.attr("rel")
                .split(Regex("\\s+"))
                .any { it.equals("canonical", ignoreCase = true) }
        }?.attr("href")?.takeIf { it.isNotBlank() }

    fun readJsonLdRoots(document: Document): List<JSONObject> {
        var remainingCharacters = MAX_JSON_LD_CHARACTERS
        var scriptCount = 0
        val roots = mutableListOf<JSONObject>()

        for (script in document.select("script")) {
            if (scriptCount >= MAX_JSON_LD_SCRIPTS || remainingCharacters <= 0) break
            if (!script.attr("type").equals("application/ld+json", ignoreCase = true)) continue

            val data = script.data()
            if (data.length > remainingCharacters) {
                remainingCharacters = 0
                continue
            }
            remainingCharacters -= data.length
            scriptCount++

            val parsed = try {
                JSONObject(data)
            } catch (exception: Exception) {
                try {
                    JSONArray(data)
                } catch (exception: Exception) {
                    continue
                }
            }
            when (parsed) {
                is JSONObject -> roots += parsed
                is JSONArray -> {
                    for (index in 0 until parsed.length()) {
                        (parsed.opt(index) as? JSONObject)?.let(roots::add)
                    }
                }
            }
        }
        return roots
    }

    private fun readJsonLd(document: Document, baseUrl: HttpUrl): JsonLdFields {
        val candidates = mutableListOf<JSONObject>()
        for (root in readJsonLdRoots(document)) {
            collectJsonLdObjects(root, candidates, depth = 0)
        }

        for (candidate in candidates) {
            val fields = readJsonLdObject(candidate)
            if (fields.hasAny) return fields
        }
        return JsonLdFields()
    }

    private fun collectJsonLdObjects(
        value: Any?,
        output: MutableList<JSONObject>,
        depth: Int,
    ) {
        if (depth > MAX_JSON_LD_DEPTH || output.size >= MAX_JSON_LD_SCRIPTS) return
        when (value) {
            is JSONObject -> {
                if (isSupportedJsonLdType(value.opt("@type"))) {
                    output += value
                }
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == "@graph" || key == "mainEntity" || key == "itemListElement") {
                        collectJsonLdObjects(value.opt(key), output, depth + 1)
                    }
                }
            }

            is JSONArray -> {
                for (index in 0 until value.length()) {
                    collectJsonLdObjects(value.opt(index), output, depth + 1)
                }
            }
        }
    }

    private fun isSupportedJsonLdType(value: Any?): Boolean {
        val types = when (value) {
            is String -> listOf(value)
            is JSONArray -> (0 until value.length()).mapNotNull { value.optString(it, null) }
            else -> emptyList()
        }
        return types.any { type ->
            type.lowercase(Locale.ROOT) in SUPPORTED_JSON_LD_TYPES
        }
    }

    private fun readJsonLdObject(value: JSONObject): JsonLdFields = JsonLdFields(
        title = firstNonBlank(
            textValue(value.opt("headline")),
            textValue(value.opt("name")),
        ),
        description = textValue(value.opt("description")),
        siteName = publisherName(value.opt("publisher")),
        author = authorName(value.opt("author")),
        url = textValue(value.opt("url")),
        image = imageUrl(value.opt("image")),
    )

    private fun textValue(value: Any?): String? = when (value) {
        is String -> value.takeIf { it.isNotBlank() }
        is Number -> value.toString()
        else -> null
    }

    private fun authorName(value: Any?): String? = when (value) {
        is String -> value.takeIf { it.isNotBlank() }
        is JSONObject -> textValue(value.opt("name"))
        is JSONArray -> (0 until value.length())
            .mapNotNull { authorName(value.opt(it)) }
            .firstOrNull()

        else -> null
    }

    private fun publisherName(value: Any?): String? = when (value) {
        is String -> value.takeIf { it.isNotBlank() }
        is JSONObject -> textValue(value.opt("name"))
        is JSONArray -> (0 until value.length())
            .mapNotNull { publisherName(value.opt(it)) }
            .firstOrNull()

        else -> null
    }

    private fun imageUrl(value: Any?): String? = when (value) {
        is String -> value.takeIf { it.isNotBlank() }
        is JSONObject -> textValue(value.opt("url"))
        is JSONArray -> (0 until value.length())
            .mapNotNull { imageUrl(value.opt(it)) }
            .firstOrNull()

        else -> null
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    private fun sanitizeText(value: String?, maxLength: Int): String? {
        val cleaned = value
            ?.replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return cleaned.take(maxLength).trim().takeIf { it.isNotEmpty() }
    }

    private fun sanitizeUrl(value: String?): String? =
        value?.trim()?.take(UrlSafety.MAX_METADATA_URL_LENGTH)?.takeIf { it.isNotEmpty() }

    private data class JsonLdFields(
        val title: String? = null,
        val description: String? = null,
        val siteName: String? = null,
        val author: String? = null,
        val url: String? = null,
        val image: String? = null,
    ) {
        val hasAny: Boolean
            get() = title != null ||
                description != null ||
                siteName != null ||
                author != null ||
                url != null ||
                image != null
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 500
        const val MAX_DESCRIPTION_LENGTH = 5_000
        const val MAX_SITE_NAME_LENGTH = 200
        const val MAX_AUTHOR_LENGTH = 300
        const val MAX_JSON_LD_SCRIPTS = 8
        const val MAX_JSON_LD_CHARACTERS = 64_000
        const val MAX_JSON_LD_DEPTH = 6

        val SUPPORTED_JSON_LD_TYPES = setOf(
            "article",
            "blogposting",
            "discussionforumposting",
            "imageobject",
            "newsarticle",
            "socialmediaposting",
            "videoobject",
            "webpage",
        )
    }
}
