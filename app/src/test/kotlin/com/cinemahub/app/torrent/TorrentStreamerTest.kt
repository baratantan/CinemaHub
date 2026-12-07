package com.cinemahub.app.torrent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class TorrentStreamerTest {

    @Test
    fun `stream url and timeouts match specification`() {
        assertEquals("http://127.0.0.1:8090/stream", TorrentStreamer.STREAM_URL)
        assertEquals(30, TorrentStreamer.FETCH_MAGNET_TIMEOUT_SECONDS)
        assertEquals(120_000L, TorrentStreamer.PIECE_WAIT_TIMEOUT_MS)
        assertEquals("torrent", TorrentStreamer.CACHE_SUBDIR)
    }

    @Test
    fun `parseByteRange parses open, closed, suffix, and clamped ranges`() {
        val total = 1_000L

        assertEquals(0L to 999L, TorrentStreamer.parseByteRange("bytes=0-", total))
        assertEquals(100L to 499L, TorrentStreamer.parseByteRange("bytes=100-499", total))
        assertEquals(500L to 999L, TorrentStreamer.parseByteRange("bytes=500-9999", total))
        assertEquals(800L to 999L, TorrentStreamer.parseByteRange("bytes=-200", total))
        assertEquals(0L to 999L, TorrentStreamer.parseByteRange("bytes=-5000", total))
    }

    @Test
    fun `parseByteRange rejects invalid or out of bounds ranges`() {
        val total = 1_000L

        assertNull(TorrentStreamer.parseByteRange("bytes=1000-", total))
        assertNull(TorrentStreamer.parseByteRange("bytes=500-100", total))
        assertNull(TorrentStreamer.parseByteRange("bytes=-0", total))
        assertNull(TorrentStreamer.parseByteRange("bytes=abc-def", total))
        assertNull(TorrentStreamer.parseByteRange("bytes=0-", 0L))
    }

    @Test
    fun `inferVideoMimeType maps common video containers accurately`() {
        assertEquals("video/x-matroska", TorrentStreamer.inferVideoMimeType("movie.2160p.mkv"))
        assertEquals("video/mp4", TorrentStreamer.inferVideoMimeType("movie.1080p.mp4"))
        assertEquals("video/webm", TorrentStreamer.inferVideoMimeType("clip.WEBM"))
        assertEquals("video/x-msvideo", TorrentStreamer.inferVideoMimeType("old.avi"))
        assertEquals("video/quicktime", TorrentStreamer.inferVideoMimeType("sample.mov"))
        assertEquals("video/mp2t", TorrentStreamer.inferVideoMimeType("stream.ts"))
    }

    @Test
    fun `cleanCache deletes only torrent cache directory recursively`() {
        val rootCache = createTempDirectory("cinemahub_cache_test").toFile()
        try {
            val torrentDir = File(rootCache, TorrentStreamer.CACHE_SUBDIR).apply { mkdirs() }
            val nested = File(torrentDir, "sub/video.mkv").apply {
                parentFile?.mkdirs()
                writeText("cached-bytes")
            }
            val imageCacheFile = File(rootCache, "coil_image_cache/poster.jpg").apply {
                parentFile?.mkdirs()
                writeText("keep-me")
            }

            assertTrue(nested.exists())
            assertTrue(imageCacheFile.exists())

            TorrentStreamer.cleanCache(rootCache)

            assertFalse(torrentDir.exists())
            assertFalse(nested.exists())
            assertTrue(imageCacheFile.exists())
        } finally {
            rootCache.deleteRecursively()
        }
    }
}
