package com.cinemahub.app.torrent

import android.util.Log
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.libtorrent4j.AlertListener
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionHandle
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SessionParams
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import org.libtorrent4j.alerts.Alert
import org.libtorrent4j.alerts.AlertType
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.coroutines.coroutineContext

class TorrentMetadataException(
    message: String,
    val isTimeout: Boolean = false
) : IOException(message)

class TorrentPlaybackException(message: String) : IOException(message)

/**
 * In-app BitTorrent streaming engine powered by libtorrent4j + local NanoHTTPD Range server.
 * Streams sequential pieces on 127.0.0.1:8090/stream directly into ExoPlayer without external servers.
 */
object TorrentStreamer {

    private const val TAG = "TorrentStreamer"
    const val STREAM_HOST = "127.0.0.1"
    const val STREAM_PORT = 8090
    const val STREAM_URL = "http://127.0.0.1:8090/stream"
    const val CACHE_SUBDIR = "torrent"

    const val FETCH_MAGNET_TIMEOUT_SECONDS = 30
    const val PIECE_WAIT_TIMEOUT_MS = 120_000L

    private const val UPLOAD_RATE_LIMIT_BYTES = 100 * 1024 // 100 KB/s
    private const val CONNECTIONS_LIMIT = 60
    private const val ACTIVE_DOWNLOADS = 1
    private const val ACTIVE_SEEDS = 0
    private const val LOOKAHEAD_PIECES = 6

    private val sessionLock = Any()
    private val pieceLock = ReentrantLock()
    private val pieceCondition = pieceLock.newCondition()

    private val sessionManager: SessionManager by lazy { SessionManager() }

    @Volatile
    private var sessionInitialized = false

    @Volatile
    private var alertListenerRegistered = false

    @Volatile
    private var httpServer: TorrentHttpServer? = null

    @Volatile
    private var activeSession: ActiveTorrentSession? = null

    @Volatile
    private var lastCacheRootDir: File? = null

    private val alertListener: AlertListener by lazy {
        object : AlertListener {
            override fun types(): IntArray = intArrayOf(
                AlertType.PIECE_FINISHED.swig(),
                AlertType.TORRENT_ERROR.swig()
            )

            override fun alert(alert: Alert<*>) {
                pieceLock.lock()
                try {
                    pieceCondition.signalAll()
                } finally {
                    pieceLock.unlock()
                }
            }
        }
    }

    internal data class ActiveTorrentSession(
        val handle: TorrentHandle,
        val torrentInfo: TorrentInfo,
        val file: File,
        val fileSize: Long,
        val fileOffset: Long,
        val pieceLength: Long,
        val numPieces: Int,
        val mimeType: String,
        @Volatile var cancelled: Boolean = false
    )

    internal fun buildSettingsPack(): SettingsPack = SettingsPack().apply {
        uploadRateLimit(UPLOAD_RATE_LIMIT_BYTES)
        connectionsLimit(CONNECTIONS_LIMIT)
        activeDownloads(ACTIVE_DOWNLOADS)
        activeSeeds(ACTIVE_SEEDS)
        seedingOutgoingConnections(false)
        setEnableDht(true)
        setEnableLsd(true)
    }

    fun startSession() {
        synchronized(sessionLock) {
            sessionInitialized = true
            val settings = buildSettingsPack()
            if (!sessionManager.isRunning) {
                sessionManager.start(SessionParams(settings))
            } else {
                sessionManager.applySettings(settings)
            }
            if (!alertListenerRegistered) {
                sessionManager.addListener(alertListener)
                alertListenerRegistered = true
            }
        }
    }

    fun cleanCache(cacheDir: File) {
        runCatching {
            val torrentDir = File(cacheDir, CACHE_SUBDIR)
            if (torrentDir.exists()) {
                torrentDir.deleteRecursively()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to clean torrent cache", err)
        }
    }

    suspend fun prepare(magnet: String, cacheDir: File): String = withContext(Dispatchers.IO) {
        val trimmedMagnet = magnet.trim()
        if (!trimmedMagnet.startsWith("magnet:", ignoreCase = true)) {
            throw TorrentMetadataException("رابط Magnet غير صالح.")
        }

        lastCacheRootDir = cacheDir
        stopActiveTorrentOnly()
        cleanCache(cacheDir)
        startSession()

        val torrentCacheDir = File(cacheDir, CACHE_SUBDIR).apply { mkdirs() }

        val metadataBytes = runCatching {
            sessionManager.fetchMagnet(trimmedMagnet, FETCH_MAGNET_TIMEOUT_SECONDS, torrentCacheDir)
        }.getOrElse { error ->
            throw TorrentMetadataException(
                "فشل جلب بيانات التورنت: ${error.message ?: error::class.java.simpleName}",
                isTimeout = false
            )
        }

        coroutineContext.ensureActive()

        if (metadataBytes == null || metadataBytes.isEmpty()) {
            throw TorrentMetadataException(
                "انتهت مهلة جلب بيانات التورنت (30 ثانية) أو لا توجد مصادر متاحة.",
                isTimeout = true
            )
        }

        val torrentInfo = runCatching { TorrentInfo.bdecode(metadataBytes) }.getOrElse { error ->
            throw TorrentMetadataException("تعذر قراءة بيانات ملف التورنت: ${error.message}")
        }
        if (!torrentInfo.isValid || torrentInfo.numFiles() <= 0) {
            throw TorrentMetadataException("ملف التورنت لا يحتوي على ملفات قابلة للتشغيل.")
        }

        val files = torrentInfo.files()
        var largestIndex = -1
        var largestSize = -1L
        for (i in 0 until torrentInfo.numFiles()) {
            if (!files.padFileAt(i)) {
                val size = files.fileSize(i)
                if (size > largestSize) {
                    largestSize = size
                    largestIndex = i
                }
            }
        }
        if (largestIndex < 0 || largestSize <= 0L) {
            throw TorrentMetadataException("لم يتم العثور على ملف فيديو صالح داخل التورنت.")
        }

        val priorities = Priority.array(Priority.IGNORE, torrentInfo.numFiles())
        priorities[largestIndex] = Priority.TOP_PRIORITY

        sessionManager.download(
            torrentInfo,
            torrentCacheDir,
            null,
            priorities,
            null,
            TorrentFlags.SEQUENTIAL_DOWNLOAD
        )

        var handle = sessionManager.find(torrentInfo.infoHash())
        if (handle == null || !handle.isValid) {
            Thread.sleep(100L)
            handle = sessionManager.find(torrentInfo.infoHash())
        }
        if (handle == null || !handle.isValid) {
            throw TorrentPlaybackException("تعذر بدء جلسة تحميل التورنت.")
        }

        handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)
        handle.prioritizeFiles(priorities)
        handle.resume()

        val relativePath = files.filePath(largestIndex)
        val targetFile = File(torrentCacheDir, relativePath)
        val fileOffset = files.fileOffset(largestIndex)
        val pieceLength = torrentInfo.pieceLength().toLong().coerceAtLeast(1L)
        val numPieces = torrentInfo.numPieces().coerceAtLeast(1)
        val mimeType = inferVideoMimeType(files.fileName(largestIndex))

        // Prioritize opening and trailing container pieces (headers / moov / cues)
        val firstPiece = (fileOffset / pieceLength).toInt().coerceIn(0, numPieces - 1)
        val lastPiece = ((fileOffset + largestSize - 1L).coerceAtLeast(fileOffset) / pieceLength)
            .toInt()
            .coerceIn(0, numPieces - 1)
        for (offset in 0..2) {
            val p = firstPiece + offset
            if (p in 0 until numPieces && !handle.havePiece(p)) {
                handle.setPieceDeadline(p, offset * 200, TorrentHandle.ALERT_WHEN_AVAILABLE)
            }
        }
        if (lastPiece != firstPiece && !handle.havePiece(lastPiece)) {
            handle.setPieceDeadline(lastPiece, 400, TorrentHandle.ALERT_WHEN_AVAILABLE)
        }

        activeSession = ActiveTorrentSession(
            handle = handle,
            torrentInfo = torrentInfo,
            file = targetFile,
            fileSize = largestSize,
            fileOffset = fileOffset,
            pieceLength = pieceLength,
            numPieces = numPieces,
            mimeType = mimeType
        )

        startHttpServer()
        STREAM_URL
    }

    fun progress(): Float {
        val handle = activeSession?.handle ?: return 0f
        return runCatching {
            if (handle.isValid) (handle.status().progress() * 100f).coerceIn(0f, 100f) else 0f
        }.getOrDefault(0f)
    }

    fun stop() {
        stopActiveTorrentOnly()
        lastCacheRootDir?.let(::cleanCache)
    }

    fun shutdown() {
        stopActiveTorrentOnly()
        synchronized(sessionLock) {
            runCatching {
                httpServer?.closeAllConnections()
                httpServer?.stop()
            }
            httpServer = null
            if (sessionInitialized) {
                if (alertListenerRegistered) {
                    runCatching { sessionManager.removeListener(alertListener) }
                    alertListenerRegistered = false
                }
                if (sessionManager.isRunning) {
                    runCatching { sessionManager.stop() }
                }
            }
        }
        lastCacheRootDir?.let(::cleanCache)
    }

    private fun stopActiveTorrentOnly() {
        val current = activeSession
        activeSession = null
        if (current != null) {
            current.cancelled = true
            pieceLock.lock()
            try {
                pieceCondition.signalAll()
            } finally {
                pieceLock.unlock()
            }
            runCatching {
                if (current.handle.isValid) {
                    sessionManager.remove(current.handle, SessionHandle.DELETE_FILES)
                }
            }.onFailure { err ->
                Log.w(TAG, "Error removing torrent handle", err)
            }
        }
    }

    private fun startHttpServer() {
        synchronized(sessionLock) {
            val existing = httpServer
            if (existing != null && existing.isAlive) return
            val server = TorrentHttpServer()
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            httpServer = server
        }
    }

    private class TorrentHttpServer : NanoHTTPD(STREAM_HOST, STREAM_PORT) {
        override fun serve(session: IHTTPSession): Response {
            val active = activeSession
                ?: return newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, MIME_PLAINTEXT, "No active torrent stream")

            val path = session.uri.orEmpty()
            if (path != "/stream" && !path.startsWith("/stream/")) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            }

            val totalSize = active.fileSize
            if (totalSize <= 0L) {
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Empty stream")
            }

            val rangeHeader = session.headers["range"] ?: session.headers["Range"]
            val isHead = session.method == Method.HEAD

            if (rangeHeader != null && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                val parsed = parseByteRange(rangeHeader, totalSize)
                if (parsed == null) {
                    return newFixedLengthResponse(
                        Response.Status.RANGE_NOT_SATISFIABLE,
                        MIME_PLAINTEXT,
                        "Requested range not satisfiable"
                    ).apply {
                        addHeader("Content-Range", "bytes */$totalSize")
                        addHeader("Accept-Ranges", "bytes")
                    }
                }
                val (start, end) = parsed
                val contentLength = (end - start + 1L).coerceAtLeast(0L)
                val bodyStream: InputStream = if (isHead) {
                    ByteArrayInputStream(ByteArray(0))
                } else {
                    TorrentPieceInputStream(active, start, contentLength)
                }
                return newFixedLengthResponse(
                    Response.Status.PARTIAL_CONTENT,
                    active.mimeType,
                    bodyStream,
                    contentLength
                ).apply {
                    setGzipEncoding(false)
                    setChunkedTransfer(false)
                    addHeader("Accept-Ranges", "bytes")
                    addHeader("Content-Range", "bytes $start-$end/$totalSize")
                    addHeader("Content-Length", contentLength.toString())
                }
            }

            val bodyStream: InputStream = if (isHead) {
                ByteArrayInputStream(ByteArray(0))
            } else {
                TorrentPieceInputStream(active, 0L, totalSize)
            }
            return newFixedLengthResponse(
                Response.Status.OK,
                active.mimeType,
                bodyStream,
                totalSize
            ).apply {
                setGzipEncoding(false)
                setChunkedTransfer(false)
                addHeader("Accept-Ranges", "bytes")
                addHeader("Content-Length", totalSize.toString())
            }
        }
    }

    internal fun parseByteRange(header: String, totalSize: Long): Pair<Long, Long>? {
        if (totalSize <= 0L) return null
        val spec = header.substringAfter("=", "").substringBefore(",").trim()
        if (!spec.contains("-")) return null
        val parts = spec.split("-", limit = 2)
        val startStr = parts[0].trim()
        val endStr = parts.getOrElse(1) { "" }.trim()

        return if (startStr.isEmpty()) {
            val suffixLen = endStr.toLongOrNull() ?: return null
            if (suffixLen <= 0L) return null
            val start = (totalSize - suffixLen).coerceAtLeast(0L)
            start to (totalSize - 1L)
        } else {
            val start = startStr.toLongOrNull() ?: return null
            if (start < 0L || start >= totalSize) return null
            val end = if (endStr.isEmpty()) {
                totalSize - 1L
            } else {
                (endStr.toLongOrNull() ?: return null).coerceAtMost(totalSize - 1L)
            }
            if (end < start) return null
            start to end
        }
    }

    internal fun inferVideoMimeType(fileName: String): String =
        when (fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "ts", "m2ts" -> "video/mp2t"
            "mov" -> "video/quicktime"
            else -> "video/mp4"
        }

    private class TorrentPieceInputStream(
        private val session: ActiveTorrentSession,
        startOffset: Long,
        bytesToRead: Long
    ) : InputStream() {

        private var cursor: Long = startOffset
        private var remaining: Long = bytesToRead
        private var raf: RandomAccessFile? = null
        private var lastPrioritizedPiece: Int = -1

        @Volatile
        private var closed: Boolean = false

        private val singleByteBuffer = ByteArray(1)

        override fun read(): Int {
            val count = read(singleByteBuffer, 0, 1)
            return if (count <= 0) -1 else (singleByteBuffer[0].toInt() and 0xFF)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (closed || session.cancelled) throw IOException("Torrent stream closed")
            if (remaining <= 0L || cursor >= session.fileSize) return -1

            val globalOffset = session.fileOffset + cursor
            val pieceIndex = (globalOffset / session.pieceLength)
                .toInt()
                .coerceIn(0, session.numPieces - 1)

            prioritizePiecesAround(pieceIndex)
            waitForPiece(pieceIndex)

            val offsetInPiece = globalOffset % session.pieceLength
            val pieceSize = session.torrentInfo.pieceSize(pieceIndex).toLong().coerceAtLeast(1L)
            val availableInPiece = (pieceSize - offsetInPiece).coerceAtLeast(1L)
            val maxToRead = minOf(len.toLong(), remaining, availableInPiece).toInt()
            if (maxToRead <= 0) return -1

            val activeRaf = ensureRafOpen()
            activeRaf.seek(cursor)
            val readBytes = activeRaf.read(b, off, maxToRead)
            if (readBytes > 0) {
                cursor += readBytes
                remaining -= readBytes
            }
            return readBytes
        }

        private fun prioritizePiecesAround(currentPiece: Int) {
            if (currentPiece == lastPrioritizedPiece) return
            lastPrioritizedPiece = currentPiece
            val handle = session.handle
            if (!handle.isValid) return
            for (offset in 0 until LOOKAHEAD_PIECES) {
                val p = currentPiece + offset
                if (p in 0 until session.numPieces && !handle.havePiece(p)) {
                    handle.setPieceDeadline(p, offset * 250, TorrentHandle.ALERT_WHEN_AVAILABLE)
                }
            }
        }

        private fun waitForPiece(pieceIndex: Int) {
            val handle = session.handle
            if (handle.havePiece(pieceIndex)) return

            val deadlineMs = System.currentTimeMillis() + PIECE_WAIT_TIMEOUT_MS
            pieceLock.lock()
            try {
                while (!handle.havePiece(pieceIndex)) {
                    if (closed || session.cancelled || !handle.isValid) {
                        throw IOException("Torrent playback stopped while waiting for piece $pieceIndex")
                    }
                    val remainingWaitMs = deadlineMs - System.currentTimeMillis()
                    if (remainingWaitMs <= 0L) {
                        throw TorrentMetadataException(
                            "انتهت مهلة انتظار تحميل الفيديو (دقيقتان).",
                            isTimeout = true
                        )
                    }
                    // Ensure deadline remains active on the requested piece
                    handle.setPieceDeadline(pieceIndex, 0, TorrentHandle.ALERT_WHEN_AVAILABLE)
                    pieceCondition.await(minOf(remainingWaitMs, 150L), TimeUnit.MILLISECONDS)
                }
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Torrent stream interrupted", interrupted)
            } finally {
                pieceLock.unlock()
            }
        }

        private fun ensureRafOpen(): RandomAccessFile {
            raf?.let { return it }
            val startWait = System.currentTimeMillis()
            while (!session.file.exists()) {
                if (closed || session.cancelled) throw IOException("Torrent stream closed")
                if (System.currentTimeMillis() - startWait > 5_000L) {
                    throw IOException("Torrent output file unavailable: ${session.file.name}")
                }
                Thread.sleep(50L)
            }
            return RandomAccessFile(session.file, "r").also { raf = it }
        }

        override fun close() {
            closed = true
            pieceLock.lock()
            try {
                pieceCondition.signalAll()
            } finally {
                pieceLock.unlock()
            }
            runCatching { raf?.close() }
            raf = null
        }
    }
}
