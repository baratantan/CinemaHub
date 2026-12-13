package com.cinemahub.app.data.preferences

import android.content.Context
import java.util.Locale

/**
 * Persists the last watched playback position (in milliseconds) locally per movie or per episode.
 * Live TV streams are excluded. Positions near the start (< 5s) or end (>= 95% / last 10s) are
 * cleared so finished titles restart cleanly from the beginning.
 */
object PlaybackPositionStore {
    private const val PREFS_NAME = "cinemahub_playback_positions"
    const val MIN_RESUME_POSITION_MS = 5_000L
    private const val END_COMPLETION_MARGIN_MS = 10_000L
    private val EPISODE_CODE_REGEX = Regex("S(\\d{1,2})\\s*E(\\d{1,3})", RegexOption.IGNORE_CASE)

    fun buildKey(
        itemId: String,
        itemType: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeLabel: String = "",
        title: String = "",
        imdbId: String? = null,
        videoUrl: String = "",
        isLiveStream: Boolean = false
    ): String? {
        if (isLiveStream || itemType.equals("tv", ignoreCase = true)) {
            return null
        }

        val normalizedType = itemType.trim().lowercase(Locale.ROOT).ifBlank { "movie" }
        val baseId = itemId.trim()
            .ifBlank { imdbId?.trim().orEmpty() }
            .ifBlank { title.trim() }
            .ifBlank { videoUrl.trim() }
        if (baseId.isBlank()) {
            return null
        }

        val parsedPair = parseSeasonEpisode(episodeLabel.ifBlank { title })
        val resolvedSeason = seasonNumber ?: parsedPair?.first
        val resolvedEpisode = episodeNumber ?: parsedPair?.second

        val episodeKeyPart = when {
            resolvedSeason != null && resolvedEpisode != null -> "s${resolvedSeason}e${resolvedEpisode}"
            resolvedEpisode != null -> "e${resolvedEpisode}"
            episodeLabel.isNotBlank() -> episodeLabel.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_")
            else -> null
        }

        return if (episodeKeyPart != null) {
            "$normalizedType:$baseId:$episodeKeyPart"
        } else {
            "$normalizedType:$baseId"
        }
    }

    fun normalizePositionToStore(positionMs: Long, durationMs: Long): Long {
        if (positionMs < MIN_RESUME_POSITION_MS) return 0L
        if (durationMs > 0L) {
            val completionCutoff = (durationMs - END_COMPLETION_MARGIN_MS)
                .coerceAtMost((durationMs * 95L) / 100L)
                .coerceAtLeast(MIN_RESUME_POSITION_MS)
            if (positionMs >= completionCutoff) {
                return 0L
            }
        }
        return positionMs
    }

    fun formatTimestamp(milliseconds: Long): String {
        val safe = milliseconds.coerceAtLeast(0L)
        val seconds = (safe / 1_000L) % 60L
        val minutes = (safe / 60_000L) % 60L
        val hours = safe / 3_600_000L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun getPositionMs(context: Context, key: String?): Long {
        if (key.isNullOrBlank()) return 0L
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getLong(key, 0L)
        return if (stored >= MIN_RESUME_POSITION_MS) stored else 0L
    }

    fun savePosition(context: Context, key: String?, positionMs: Long, durationMs: Long) {
        if (key.isNullOrBlank()) return
        val normalized = normalizePositionToStore(positionMs, durationMs)
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        if (normalized <= 0L) {
            editor.remove(key)
        } else {
            editor.putLong(key, normalized)
        }
        editor.apply()
    }

    fun clearPosition(context: Context, key: String?) {
        if (key.isNullOrBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }

    fun countSavedPositions(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.values.count { value ->
            (value as? Long)?.let { it >= MIN_RESUME_POSITION_MS } ?: false
        }
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun parseSeasonEpisode(raw: String): Pair<Int, Int>? {
        val match = EPISODE_CODE_REGEX.find(raw) ?: return null
        val season = match.groupValues[1].toIntOrNull() ?: return null
        val episode = match.groupValues[2].toIntOrNull() ?: return null
        return season to episode
    }
}
