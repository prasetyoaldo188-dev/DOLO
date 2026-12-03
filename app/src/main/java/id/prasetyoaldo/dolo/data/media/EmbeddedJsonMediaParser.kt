package id.prasetyoaldo.dolo.data.media

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document

class EmbeddedJsonMediaParser {
    fun scriptTexts(document: Document): List<String> {
        val texts = mutableListOf<String>()
        var remaining = MAX_SCRIPT_CHARACTERS
        for (script in document.select("script")) {
            if (texts.size >= MAX_SCRIPTS || remaining <= 0) break
            if (script.attr("type").equals("application/ld+json", ignoreCase = true)) continue
            val data = script.data()
            if (data.isBlank()) continue
            if (data.length > remaining) break
            remaining -= data.length
            texts += data
        }
        return texts
    }

    fun parseJsonScripts(document: Document): List<Any> {
        val output = mutableListOf<Any>()
        for (text in scriptTexts(document)) {
            val trimmed = text.trim()
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) continue
            parseJson(trimmed)?.let(output::add)
        }
        return output
    }

    fun parseJsonValue(value: String): Any? = parseJson(value.trim())

    fun extractObjectAfter(text: String, marker: String): JSONObject? {
        val markerIndex = text.indexOf(marker)
        if (markerIndex < 0) return null
        val start = text.indexOf('{', markerIndex + marker.length)
        if (start < 0) return null
        val end = findMatchingBrace(text, start) ?: return null
        if (end <= start) return null
        return parseJson(text.substring(start, end + 1)) as? JSONObject
    }

    fun walk(value: Any?, visit: (JSONObject) -> Unit) {
        var visited = 0
        fun walkValue(current: Any?, depth: Int) {
            if (depth > MAX_JSON_DEPTH || visited >= MAX_JSON_OBJECTS) return
            when (current) {
                is JSONObject -> {
                    visited++
                    visit(current)
                    val keys = current.keys()
                    while (keys.hasNext()) {
                        walkValue(current.opt(keys.next()), depth + 1)
                    }
                }

                is JSONArray -> {
                    for (index in 0 until current.length()) {
                        walkValue(current.opt(index), depth + 1)
                    }
                }
            }
        }
        walkValue(value, depth = 0)
    }

    fun collectObjectsWithKey(value: Any?, key: String): List<JSONObject> {
        val output = mutableListOf<JSONObject>()
        walk(value) { objectValue ->
            if (objectValue.has(key) && !objectValue.isNull(key)) output += objectValue
        }
        return output
    }

    fun findObjectWithKey(value: Any?, key: String): JSONObject? =
        collectObjectsWithKey(value, key).firstOrNull()

    fun string(value: Any?): String? = when (value) {
        is String -> value.trim().takeIf { it.isNotEmpty() }
        is Number -> value.toString()
        is JSONObject -> firstNonBlank(
            string(value.opt("url")),
            string(value.opt("contentUrl")),
        )

        else -> null
    }

    fun stringList(value: Any?): List<String> = when (value) {
        is String -> listOfNotNull(string(value))
        is JSONArray -> (0 until value.length()).mapNotNull { string(value.opt(it)) }
        else -> emptyList()
    }

    fun int(value: Any?): Int? = when (value) {
        is Number -> value.toInt().takeIf { it > 0 }
        is String -> value.trim().toIntOrNull()?.takeIf { it > 0 }
        else -> null
    }

    fun long(value: Any?): Long? = when (value) {
        is Number -> value.toLong().takeIf { it > 0 }
        is String -> value.trim().toLongOrNull()?.takeIf { it > 0 }
        else -> null
    }

    fun array(value: Any?): JSONArray? = value as? JSONArray

    fun objectValue(value: Any?): JSONObject? = value as? JSONObject

    fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    fun isManifestMime(value: String?): Boolean {
        val normalized = value?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) ?: return false
        return normalized in MANIFEST_MIME_TYPES
    }

    fun isTextMime(value: String?): Boolean =
        value?.trim()?.lowercase(Locale.ROOT)?.startsWith("text/") == true

    private fun parseJson(value: String): Any? = try {
        JSONObject(value)
    } catch (exception: Exception) {
        try {
            JSONArray(value)
        } catch (exception: Exception) {
            null
        }
    }

    private fun findMatchingBrace(text: String, start: Int): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until text.length) {
            val char = text[index]
            if (inString) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> inString = false
                }
                continue
            }
            when (char) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private companion object {
        const val MAX_SCRIPTS = 20
        const val MAX_SCRIPT_CHARACTERS = 128_000
        const val MAX_JSON_DEPTH = 8
        const val MAX_JSON_OBJECTS = 500
        val MANIFEST_MIME_TYPES = setOf(
            "application/vnd.apple.mpegurl",
            "application/x-mpegurl",
            "application/dash+xml",
        )
    }
}
