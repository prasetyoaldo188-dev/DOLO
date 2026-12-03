package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence

data class DeduplicatedCandidates(
    val candidates: List<MediaCandidate>,
    val duplicateCount: Int,
)

class MediaCandidateDeduplicator {
    fun deduplicate(candidates: List<MediaCandidate>): DeduplicatedCandidates {
        val selected = linkedMapOf<String, MediaCandidate>()
        var duplicates = 0
        for (candidate in candidates) {
            val key = key(candidate)
            val existing = selected[key]
            if (existing == null) {
                selected[key] = candidate
                continue
            }
            duplicates++
            if (completeness(candidate) > completeness(existing)) {
                selected[key] = candidate
            }
        }
        return DeduplicatedCandidates(
            candidates = selected.values.toList(),
            duplicateCount = duplicates,
        )
    }

    private fun key(candidate: MediaCandidate): String = buildString {
        append(candidate.url)
        append('|')
        append(candidate.mediaType.storageValue)
        append('|')
        append(candidate.format.storageValue)
        append('|')
        append(candidate.isManifest)
    }

    private fun completeness(candidate: MediaCandidate): Int {
        var score = 0
        if (candidate.mimeType != null) score += 2
        if (candidate.title != null) score += 2
        if (candidate.width != null) score += 1
        if (candidate.height != null) score += 1
        if (candidate.durationSeconds != null) score += 1
        if (candidate.bitrateKbps != null) score += 1
        if (candidate.fileSizeBytes != null) score += 1
        if (candidate.qualityLabel != null) score += 1
        if (candidate.confidence == MediaExtractionConfidence.HIGH) {
            score += 2
        }
        return score
    }
}
