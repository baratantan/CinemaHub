package com.cinemahub.app.data.network

/**
 * Ensures TMDB and Cinemeta (Metahub) media artwork URLs resolve to high-resolution
 * official variants rather than low-resolution thumbnails.
 */
object ImageUrlUtils {
    private val TMDB_SIZE_REGEX = Regex("""(https?://image\.tmdb\.org/t/p/)(w\d+|h\d+|original)(/.*)""")
    private val METAHUB_POSTER_REGEX = Regex("""(https?://images\.metahub\.space/poster/)(small|medium)(/.*)""")
    private val METAHUB_BACKGROUND_REGEX = Regex("""(https?://images\.metahub\.space/background/)(small|medium)(/.*)""")

    fun upgradeHeroImageUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return when {
            TMDB_SIZE_REGEX.matches(trimmed) -> {
                val match = TMDB_SIZE_REGEX.matchEntire(trimmed) ?: return trimmed
                "${match.groupValues[1]}w1280${match.groupValues[3]}"
            }
            METAHUB_BACKGROUND_REGEX.containsMatchIn(trimmed) ->
                METAHUB_BACKGROUND_REGEX.replace(trimmed, "$1large$3")
            METAHUB_POSTER_REGEX.containsMatchIn(trimmed) ->
                METAHUB_POSTER_REGEX.replace(trimmed, "$1large$3")
            else -> trimmed
        }
    }

    fun upgradePosterCardUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return when {
            TMDB_SIZE_REGEX.matches(trimmed) -> {
                val match = TMDB_SIZE_REGEX.matchEntire(trimmed) ?: return trimmed
                val size = match.groupValues[2]
                val targetSize = if (size == "h632") "h632" else "w500"
                "${match.groupValues[1]}$targetSize${match.groupValues[3]}"
            }
            METAHUB_POSTER_REGEX.containsMatchIn(trimmed) ->
                METAHUB_POSTER_REGEX.replace(trimmed, "$1medium$3")
            METAHUB_BACKGROUND_REGEX.containsMatchIn(trimmed) ->
                METAHUB_BACKGROUND_REGEX.replace(trimmed, "$1medium$3")
            else -> trimmed
        }
    }

    fun upgradeThumbnailUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return when {
            TMDB_SIZE_REGEX.matches(trimmed) -> {
                val match = TMDB_SIZE_REGEX.matchEntire(trimmed) ?: return trimmed
                "${match.groupValues[1]}w500${match.groupValues[3]}"
            }
            METAHUB_POSTER_REGEX.containsMatchIn(trimmed) ->
                METAHUB_POSTER_REGEX.replace(trimmed, "$1medium$3")
            METAHUB_BACKGROUND_REGEX.containsMatchIn(trimmed) ->
                METAHUB_BACKGROUND_REGEX.replace(trimmed, "$1medium$3")
            else -> trimmed
        }
    }
}
