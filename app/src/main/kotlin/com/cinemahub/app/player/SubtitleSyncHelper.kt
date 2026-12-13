package com.cinemahub.app.player

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Shifts SRT / VTT subtitle cue timestamps by [offsetMs] (positive delays subtitles, negative
 * advances them) into app cache files so ExoPlayer renders external subtitles accurately in sync.
 */
object SubtitleSyncHelper {

    private val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val TIMELINE_REGEX = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})([.,])(\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})([.,])(\d{3})(.*)"""
    )

    suspend fun prepareShiftedSubtitleUri(
        context: Context,
        sourceUrl: String,
        offsetMs: Long,
        headers: Map<String, String>
    ): String? = withContext(Dispatchers.IO) {
        if (offsetMs == 0L || sourceUrl.isBlank()) return@withContext sourceUrl
        val rawText = readSubtitleContent(context, sourceUrl, headers) ?: return@withContext null
        val isVtt = sourceUrl.contains(".vtt", ignoreCase = true) ||
            rawText.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("WEBVTT", ignoreCase = true)
        val shifted = shiftSubtitleText(rawText, offsetMs, isVtt)

        val dir = File(context.cacheDir, "synced_subs").apply { mkdirs() }
        val ext = if (isVtt) "vtt" else "srt"
        val fileName = "sub_${sourceUrl.hashCode()}_${offsetMs}.$ext"
        val outFile = File(dir, fileName)
        outFile.writeText(shifted, Charsets.UTF_8)
        Uri.fromFile(outFile).toString()
    }

    internal fun shiftSubtitleText(raw: String, offsetMs: Long, isVtt: Boolean): String {
        if (offsetMs == 0L) return raw
        val separator = if (isVtt) '.' else ','
        val lines = raw.lines()
        val out = ArrayList<String>(lines.size)
        for (line in lines) {
            val match = TIMELINE_REGEX.matchEntire(line.trimEnd('\r'))
            if (match == null) {
                out += line
            } else {
                val startMs = parseTimestampToMs(
                    hoursPart = match.groupValues[1],
                    minutesPart = match.groupValues[2],
                    secondsPart = match.groupValues[3],
                    millisPart = match.groupValues[5]
                )
                val endMs = parseTimestampToMs(
                    hoursPart = match.groupValues[6],
                    minutesPart = match.groupValues[7],
                    secondsPart = match.groupValues[8],
                    millisPart = match.groupValues[10]
                )
                val newStart = (startMs + offsetMs).coerceAtLeast(0L)
                val newEnd = (endMs + offsetMs).coerceAtLeast(newStart + 200L)
                val suffix = match.groupValues[11]
                out += "${formatMs(newStart, separator)} --> ${formatMs(newEnd, separator)}$suffix"
            }
        }
        return out.joinToString("\n")
    }

    internal fun formatSyncOffset(offsetMs: Long): String {
        if (offsetMs == 0L) return "0.0s"
        val secs = offsetMs / 1000.0
        val sign = if (secs > 0) "+" else ""
        return String.format(Locale.US, "%s%.1fs", sign, secs)
    }

    private fun parseTimestampToMs(
        hoursPart: String,
        minutesPart: String,
        secondsPart: String,
        millisPart: String
    ): Long {
        val h = hoursPart.trimEnd(':').toLongOrNull() ?: 0L
        val m = minutesPart.toLongOrNull() ?: 0L
        val s = secondsPart.toLongOrNull() ?: 0L
        val ms = millisPart.toLongOrNull() ?: 0L
        return h * 3_600_000L + m * 60_000L + s * 1_000L + ms
    }

    private fun formatMs(totalMs: Long, separator: Char): String {
        val safe = totalMs.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe / 60_000L) % 60L
        val seconds = (safe / 1_000L) % 60L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, separator, millis)
    }

    private fun readSubtitleContent(
        context: Context,
        sourceUrl: String,
        headers: Map<String, String>
    ): String? = runCatching {
        if (sourceUrl.startsWith("http://", ignoreCase = true) || sourceUrl.startsWith("https://", ignoreCase = true)) {
            val builder = Request.Builder().url(sourceUrl)
            headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) builder.header(k, v) }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } else {
            val uri = Uri.parse(sourceUrl)
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }
    }.getOrNull()
}
