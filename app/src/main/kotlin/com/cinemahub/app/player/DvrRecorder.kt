package com.cinemahub.app.player

import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class DvrRecording(
    val file: File,
    val title: String,
    val sizeBytes: Long,
    val createdAtMs: Long
)

data class DvrRecorderState(
    val isRecording: Boolean = false,
    val recordingTitle: String = "",
    val elapsedSeconds: Long = 0L,
    val bytesWritten: Long = 0L,
    val activeFile: File? = null,
    val lastSavedFile: File? = null,
    val errorMessage: String? = null
)

internal data class HlsParsedPlaylist(
    val isMaster: Boolean,
    val variantUrl: String? = null,
    val targetDurationMs: Long = 4_000L,
    val initMapUrl: String? = null,
    val encryptionMethod: String? = null,
    val encryptionKeyUrl: String? = null,
    val encryptionIvHex: String? = null,
    val mediaSequence: Long = 0L,
    val segments: List<String> = emptyList(),
    val isEndList: Boolean = false
)

class DvrRecorder(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(DvrRecorderState())
    val state: StateFlow<DvrRecorderState> = _state.asStateFlow()

    private var recordJob: Job? = null
    private var timerJob: Job? = null

    fun startRecording(
        streamUrl: String,
        title: String,
        headers: Map<String, String>,
        isRtl: Boolean
    ) {
        if (_state.value.isRecording) return
        val trimmedUrl = streamUrl.trim()
        if (!trimmedUrl.startsWith("http://", ignoreCase = true) &&
            !trimmedUrl.startsWith("https://", ignoreCase = true)
        ) {
            _state.value = _state.value.copy(
                errorMessage = if (isRtl) "التسجيل يدعم روابط البث المباشر HTTP/HLS فقط." else "DVR recording supports HTTP/HLS streams only."
            )
            return
        }

        val dir = getRecordingsDir(appContext).apply { mkdirs() }
        val safeName = sanitizeFileName(title.ifBlank { "CineStream_DVR" })
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val isHlsHint = trimmedUrl.contains(".m3u8", ignoreCase = true)
        val extension = if (isHlsHint) "ts" else guessExtensionFromUrl(trimmedUrl)
        val outFile = File(dir, "${safeName}_$stamp.$extension")

        _state.value = DvrRecorderState(
            isRecording = true,
            recordingTitle = title,
            elapsedSeconds = 0L,
            bytesWritten = 0L,
            activeFile = outFile,
            lastSavedFile = null,
            errorMessage = null
        )

        timerJob?.cancel()
        timerJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            while (isActive) {
                val elapsed = ((System.currentTimeMillis() - startedAt) / 1_000L).coerceAtLeast(0L)
                _state.value = _state.value.copy(elapsedSeconds = elapsed)
                delay(1_000L)
            }
        }

        recordJob?.cancel()
        recordJob = scope.launch {
            var writtenTotal = 0L
            try {
                val probeReq = buildRequest(trimmedUrl, headers)
                val probeResp = httpClient.newCall(probeReq).execute()
                if (!probeResp.isSuccessful) {
                    probeResp.close()
                    throw IllegalStateException("HTTP ${probeResp.code}")
                }
                val contentType = probeResp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                val isPlaylist = isHlsHint ||
                    contentType.contains("mpegurl") ||
                    contentType.contains("m3u")

                if (isPlaylist) {
                    val firstBody = probeResp.body?.string().orEmpty()
                    probeResp.close()
                    recordHlsLoop(
                        initialPlaylistUrl = trimmedUrl,
                        initialPlaylistBody = firstBody,
                        headers = headers,
                        outFile = outFile,
                        isRtl = isRtl,
                        onBytesWritten = { added ->
                            writtenTotal += added
                            _state.value = _state.value.copy(bytesWritten = writtenTotal)
                        }
                    )
                } else {
                    val body = probeResp.body ?: run {
                        probeResp.close()
                        throw IllegalStateException("Empty stream body")
                    }
                    body.byteStream().use { input ->
                        BufferedOutputStream(FileOutputStream(outFile)).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                if (read > 0) {
                                    output.write(buffer, 0, read)
                                    writtenTotal += read
                                    _state.value = _state.value.copy(bytesWritten = writtenTotal)
                                }
                            }
                            output.flush()
                        }
                    }
                    probeResp.close()
                }
                finalizeRecording(outFile, writtenTotal, errorMsg = null)
            } catch (cancelled: CancellationException) {
                finalizeRecording(outFile, writtenTotal, errorMsg = null)
                throw cancelled
            } catch (err: Exception) {
                finalizeRecording(
                    outFile,
                    writtenTotal,
                    errorMsg = err.message ?: if (isRtl) "تعذر تسجيل البث" else "Recording failed"
                )
            }
        }
    }

    fun stopRecording() {
        if (!_state.value.isRecording && recordJob?.isActive != true) return
        timerJob?.cancel()
        recordJob?.cancel()
        val activeFile = _state.value.activeFile
        val bytes = activeFile?.takeIf(File::exists)?.length() ?: _state.value.bytesWritten
        finalizeRecording(activeFile, bytes, errorMsg = null)
    }

    fun clearNoticeAndError() {
        _state.value = _state.value.copy(lastSavedFile = null, errorMessage = null)
    }

    fun listRecordings(): List<DvrRecording> {
        val dir = getRecordingsDir(appContext)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && (it.extension.equals("ts", true) || it.extension.equals("mp4", true) || it.extension.equals("mkv", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                DvrRecording(
                    file = file,
                    title = file.nameWithoutExtension.replace('_', ' '),
                    sizeBytes = file.length(),
                    createdAtMs = file.lastModified()
                )
            }
            .orEmpty()
    }

    fun deleteRecording(file: File): Boolean {
        val canonicalDir = runCatching { getRecordingsDir(appContext).canonicalPath }.getOrNull() ?: return false
        val canonicalFile = runCatching { file.canonicalPath }.getOrNull() ?: return false
        if (!canonicalFile.startsWith(canonicalDir + File.separator)) return false
        return runCatching { file.delete() }.getOrDefault(false)
    }

    fun release() {
        stopRecording()
        scope.cancel()
    }

    private suspend fun recordHlsLoop(
        initialPlaylistUrl: String,
        initialPlaylistBody: String,
        headers: Map<String, String>,
        outFile: File,
        isRtl: Boolean,
        onBytesWritten: (Long) -> Unit
    ) {
        var activePlaylistUrl = initialPlaylistUrl
        var activeBody = initialPlaylistBody
        val seenSegments = LinkedHashSet<String>()
        var wroteInitMap = false
        var cachedKeyUrl: String? = null
        var cachedKeyBytes: ByteArray? = null

        // Resolve master playlist if needed (up to 2 hops)
        repeat(2) {
            val parsed = parseHlsPlaylist(activePlaylistUrl, activeBody)
            if (parsed.isMaster && !parsed.variantUrl.isNullOrBlank()) {
                activePlaylistUrl = parsed.variantUrl
                activeBody = fetchText(activePlaylistUrl, headers)
            } else {
                return@repeat
            }
        }

        BufferedOutputStream(FileOutputStream(outFile, true)).use { output ->
            var firstPoll = true
            while (scope.isActive && recordJob?.isActive == true) {
                val playlistText = if (firstPoll) {
                    firstPoll = false
                    activeBody
                } else {
                    fetchText(activePlaylistUrl, headers)
                }
                val parsed = parseHlsPlaylist(activePlaylistUrl, playlistText)
                if (parsed.encryptionMethod != null &&
                    !parsed.encryptionMethod.equals("NONE", ignoreCase = true) &&
                    !parsed.encryptionMethod.equals("AES-128", ignoreCase = true)
                ) {
                    throw IllegalStateException(
                        if (isRtl) "هذا البث مشفّر (${parsed.encryptionMethod}) ولا يدعم التسجيل." else "Encrypted stream (${parsed.encryptionMethod}) cannot be recorded."
                    )
                }

                if (!wroteInitMap && !parsed.initMapUrl.isNullOrBlank()) {
                    val mapBytes = fetchBytes(parsed.initMapUrl, headers)
                    if (mapBytes.isNotEmpty()) {
                        output.write(mapBytes)
                        output.flush()
                        onBytesWritten(mapBytes.size.toLong())
                    }
                    wroteInitMap = true
                }

                val keyUrl = parsed.encryptionKeyUrl
                val keyBytes = if (parsed.encryptionMethod.equals("AES-128", ignoreCase = true) && !keyUrl.isNullOrBlank()) {
                    if (keyUrl != cachedKeyUrl || cachedKeyBytes == null) {
                        cachedKeyUrl = keyUrl
                        cachedKeyBytes = fetchBytes(keyUrl, headers)
                    }
                    cachedKeyBytes
                } else {
                    null
                }

                val newSegments = parsed.segments.filterNot { seenSegments.contains(it) }
                newSegments.forEachIndexed { idx, segUrl ->
                    if (!scope.isActive || recordJob?.isActive != true) return@use
                    val rawSeg = fetchBytes(segUrl, headers)
                    val segBytes = if (keyBytes != null && keyBytes.size == 16) {
                        decryptAes128Segment(
                            encrypted = rawSeg,
                            keyBytes = keyBytes,
                            ivHex = parsed.encryptionIvHex,
                            sequenceNumber = parsed.mediaSequence + (parsed.segments.indexOf(segUrl).coerceAtLeast(idx))
                        )
                    } else {
                        rawSeg
                    }
                    if (segBytes.isNotEmpty()) {
                        output.write(segBytes)
                        output.flush()
                        onBytesWritten(segBytes.size.toLong())
                    }
                    seenSegments.add(segUrl)
                    while (seenSegments.size > 400) {
                        val oldest = seenSegments.firstOrNull() ?: break
                        seenSegments.remove(oldest)
                    }
                }

                if (parsed.isEndList) {
                    break
                }
                val pollDelayMs = (parsed.targetDurationMs / 2L).coerceIn(1_500L, 4_500L)
                delay(pollDelayMs)
            }
        }
    }

    private fun finalizeRecording(file: File?, bytesWritten: Long, errorMsg: String?) {
        timerJob?.cancel()
        val finalSize = file?.takeIf(File::exists)?.length() ?: bytesWritten
        val validFile = if (file != null && file.exists() && finalSize > 0L) {
            file
        } else {
            runCatching { file?.delete() }
            null
        }
        _state.value = DvrRecorderState(
            isRecording = false,
            recordingTitle = "",
            elapsedSeconds = 0L,
            bytesWritten = finalSize,
            activeFile = null,
            lastSavedFile = if (errorMsg == null) validFile else null,
            errorMessage = errorMsg
        )
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder().url(url)
        val hasUa = headers.keys.any { it.equals("User-Agent", ignoreCase = true) }
        if (!hasUa) {
            builder.header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            )
        }
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                builder.header(k, v)
            }
        }
        return builder.build()
    }

    private fun fetchText(url: String, headers: Map<String, String>): String {
        httpClient.newCall(buildRequest(url, headers)).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            return resp.body?.string().orEmpty()
        }
    }

    private fun fetchBytes(url: String, headers: Map<String, String>): ByteArray {
        httpClient.newCall(buildRequest(url, headers)).execute().use { resp ->
            if (!resp.isSuccessful) return ByteArray(0)
            return resp.body?.bytes() ?: ByteArray(0)
        }
    }

    companion object {
        fun getRecordingsDir(context: Context): File {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            return File(base, "CineStream_DVR")
        }

        fun isLocalDvrUri(context: Context, rawUrl: String): Boolean {
            if (!rawUrl.startsWith("file://", ignoreCase = true)) return false
            val path = runCatching { Uri.parse(rawUrl).path }.getOrNull() ?: return false
            val canonicalTarget = runCatching { File(path).canonicalPath }.getOrNull() ?: return false
            val canonicalDir = runCatching { getRecordingsDir(context.applicationContext).canonicalPath }.getOrNull() ?: return false
            return canonicalTarget.startsWith(canonicalDir + File.separator) && File(canonicalTarget).exists()
        }

        internal fun sanitizeFileName(raw: String): String =
            raw.replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "_")
                .trim()
                .replace(Regex("\\s+"), "_")
                .replace(Regex("_+"), "_")
                .trim('_')
                .take(48)
                .ifBlank { "CineStream_DVR" }

        internal fun guessExtensionFromUrl(url: String): String {
            val path = runCatching { URI(url).path.orEmpty() }.getOrDefault(url).lowercase(Locale.ROOT)
            return when {
                path.endsWith(".mp4") || path.endsWith(".m4v") -> "mp4"
                path.endsWith(".mkv") -> "mkv"
                else -> "ts"
            }
        }

        internal fun formatBytes(bytes: Long): String {
            val safe = bytes.coerceAtLeast(0L)
            return when {
                safe < 1024L -> "$safe B"
                safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
                safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
                else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            }
        }

        internal fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
            val trimmed = relativeOrAbsolute.trim()
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                return trimmed
            }
            return runCatching {
                URI(baseUrl).resolve(trimmed).toString()
            }.getOrDefault(trimmed)
        }

        internal fun parseHlsPlaylist(playlistUrl: String, body: String): HlsParsedPlaylist {
            val lines = body.lines().map(String::trim).filter(String::isNotBlank)
            val isMaster = lines.any { it.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) }
            if (isMaster) {
                var bestBandwidth = -1L
                var bestVariant: String? = null
                var pendingBandwidth = -1L
                for (line in lines) {
                    if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                        val match = Regex("BANDWIDTH=(\\d+)", RegexOption.IGNORE_CASE).find(line)
                        pendingBandwidth = match?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                    } else if (!line.startsWith("#") && pendingBandwidth >= 0L) {
                        if (pendingBandwidth > bestBandwidth) {
                            bestBandwidth = pendingBandwidth
                            bestVariant = resolveUrl(playlistUrl, line)
                        }
                        pendingBandwidth = -1L
                    }
                }
                return HlsParsedPlaylist(isMaster = true, variantUrl = bestVariant)
            }

            var targetDurationMs = 4_000L
            var initMapUrl: String? = null
            var encMethod: String? = null
            var encKeyUrl: String? = null
            var encIvHex: String? = null
            var mediaSequence = 0L
            var isEndList = false
            val segments = mutableListOf<String>()

            for (line in lines) {
                when {
                    line.startsWith("#EXT-X-TARGETDURATION:", ignoreCase = true) -> {
                        val secs = line.substringAfter(':').trim().toDoubleOrNull() ?: 4.0
                        targetDurationMs = (secs * 1000.0).toLong().coerceAtLeast(1_500L)
                    }
                    line.startsWith("#EXT-X-MEDIA-SEQUENCE:", ignoreCase = true) -> {
                        mediaSequence = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                    }
                    line.startsWith("#EXT-X-MAP:", ignoreCase = true) -> {
                        val uriMatch = Regex("URI=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(line)
                        if (uriMatch != null) {
                            initMapUrl = resolveUrl(playlistUrl, uriMatch.groupValues[1])
                        }
                    }
                    line.startsWith("#EXT-X-KEY:", ignoreCase = true) -> {
                        encMethod = Regex("METHOD=([^,\\s]+)", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)
                        val keyUri = Regex("URI=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)
                        encKeyUrl = keyUri?.let { resolveUrl(playlistUrl, it) }
                        encIvHex = Regex("IV=0x([0-9a-fA-F]+)", RegexOption.IGNORE_CASE).find(line)?.groupValues?.getOrNull(1)
                    }
                    line.startsWith("#EXT-X-ENDLIST", ignoreCase = true) -> {
                        isEndList = true
                    }
                    !line.startsWith("#") -> {
                        segments += resolveUrl(playlistUrl, line)
                    }
                }
            }

            return HlsParsedPlaylist(
                isMaster = false,
                targetDurationMs = targetDurationMs,
                initMapUrl = initMapUrl,
                encryptionMethod = encMethod,
                encryptionKeyUrl = encKeyUrl,
                encryptionIvHex = encIvHex,
                mediaSequence = mediaSequence,
                segments = segments,
                isEndList = isEndList
            )
        }

        private fun decryptAes128Segment(
            encrypted: ByteArray,
            keyBytes: ByteArray,
            ivHex: String?,
            sequenceNumber: Long
        ): ByteArray = runCatching {
            val iv = ByteArray(16)
            if (!ivHex.isNullOrBlank()) {
                val padded = ivHex.padStart(32, '0').takeLast(32)
                for (i in 0 until 16) {
                    iv[i] = padded.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
            } else {
                var seq = sequenceNumber
                for (i in 15 downTo 8) {
                    iv[i] = (seq and 0xFF).toByte()
                    seq = seq ushr 8
                }
            }
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
            cipher.doFinal(encrypted)
        }.getOrDefault(encrypted)
    }
}
