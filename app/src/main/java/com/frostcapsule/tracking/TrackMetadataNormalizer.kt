package com.frostcapsule.tracking

data class NormalizedTrackKey(
    val normalizedTitle: String,
    val normalizedArtist: String
)

object TrackMetadataNormalizer {

    private val BRACKET_FEAT_REGEX = Regex("""\s*[\(\[]\s*(?:feat\.?|ft\.?|featuring)\s+[^\)\]]+[\)\]]""", RegexOption.IGNORE_CASE)
    private val TRAILING_FEAT_REGEX = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.+$""", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val DASH_SEPARATORS = listOf(" — ", " – ", " - ")

    fun resolveTitleAndArtist(rawTitle: String, rawArtist: String): Pair<String, String> {
        val cleanTitle = rawTitle.trim().replace(MULTI_SPACE_REGEX, " ")
        val cleanArtist = rawArtist.trim().replace(MULTI_SPACE_REGEX, " ")
        if (cleanArtist.isNotEmpty() || cleanTitle.isEmpty()) {
            return cleanTitle to cleanArtist
        }
        for (sep in DASH_SEPARATORS) {
            val idx = cleanTitle.indexOf(sep)
            if (idx > 0 && idx + sep.length < cleanTitle.length) {
                val left = cleanTitle.substring(0, idx).trim()
                val right = cleanTitle.substring(idx + sep.length).trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    return right to left
                }
            }
        }
        return cleanTitle to cleanArtist
    }

    fun normalizeKey(title: String, artist: String): NormalizedTrackKey {
        val normTitle = title
            .replace(BRACKET_FEAT_REGEX, "")
            .replace(TRAILING_FEAT_REGEX, "")
            .lowercase()
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        val normArtist = artist
            .lowercase()
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        return NormalizedTrackKey(normTitle, normArtist)
    }
}
