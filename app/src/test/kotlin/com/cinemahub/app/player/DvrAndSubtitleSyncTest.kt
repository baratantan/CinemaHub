package com.cinemahub.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DvrAndSubtitleSyncTest {

    @Test
    fun parseHlsPlaylist_masterSelectsHighestBandwidth() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
            low/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=3200000,RESOLUTION=1920x1080
            high/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=1500000,RESOLUTION=1280x720
            mid/index.m3u8
        """.trimIndent()

        val parsed = DvrRecorder.parseHlsPlaylist("https://cdn.example.com/live/master.m3u8", master)
        assertTrue(parsed.isMaster)
        assertEquals("https://cdn.example.com/live/high/index.m3u8", parsed.variantUrl)
    }

    @Test
    fun parseHlsPlaylist_mediaExtractsSegmentsTargetAndEncryption() {
        val media = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:6
            #EXT-X-MEDIA-SEQUENCE:42
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin",IV=0x0000000000000000000000000000002A
            #EXTINF:6.0,
            seg_42.ts
            #EXTINF:6.0,
            seg_43.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val parsed = DvrRecorder.parseHlsPlaylist("https://cdn.example.com/live/high/index.m3u8", media)
        assertFalse(parsed.isMaster)
        assertEquals(6000L, parsed.targetDurationMs)
        assertEquals(42L, parsed.mediaSequence)
        assertEquals("AES-128", parsed.encryptionMethod)
        assertEquals("https://cdn.example.com/live/high/key.bin", parsed.encryptionKeyUrl)
        assertEquals("0000000000000000000000000000002A", parsed.encryptionIvHex)
        assertTrue(parsed.isEndList)
        assertEquals(
            listOf(
                "https://cdn.example.com/live/high/seg_42.ts",
                "https://cdn.example.com/live/high/seg_43.ts"
            ),
            parsed.segments
        )
    }

    @Test
    fun dvrHelpers_formatBytesAndSanitizeFileName() {
        assertEquals("512 B", DvrRecorder.formatBytes(512L))
        assertEquals("1.5 KB", DvrRecorder.formatBytes(1536L))
        assertEquals("2.0 MB", DvrRecorder.formatBytes(2L * 1024L * 1024L))
        assertEquals("Sky_Cinema_Live_HD", DvrRecorder.sanitizeFileName("Sky Cinema: Live/HD!"))
    }

    @Test
    fun shiftSubtitleText_shiftsSrtForwardAndClampsBackward() {
        val srt = """
            1
            00:00:01,500 --> 00:00:03,000
            مرحبا بكم

            2
            00:01:00,000 --> 00:01:02,250
            السطر الثاني
        """.trimIndent()

        val forward = SubtitleSyncHelper.shiftSubtitleText(srt, offsetMs = 1_500L, isVtt = false)
        assertTrue(forward.contains("00:00:03,000 --> 00:00:04,500"))
        assertTrue(forward.contains("00:01:01,500 --> 00:01:03,750"))

        val backward = SubtitleSyncHelper.shiftSubtitleText(srt, offsetMs = -2_000L, isVtt = false)
        assertTrue(backward.contains("00:00:00,000 --> 00:00:01,000"))
        assertTrue(backward.contains("00:00:58,000 --> 00:01:00,250"))
    }

    @Test
    fun shiftSubtitleText_preservesVttShortTimestampAndFormatsOffset() {
        val vtt = """
            WEBVTT

            00:10.500 --> 00:12.000
            Hello
        """.trimIndent()

        val shifted = SubtitleSyncHelper.shiftSubtitleText(vtt, offsetMs = 500L, isVtt = true)
        assertTrue(shifted.contains("00:00:11.000 --> 00:00:12.500"))
        assertEquals("+1.5s", SubtitleSyncHelper.formatSyncOffset(1_500L))
        assertEquals("-0.5s", SubtitleSyncHelper.formatSyncOffset(-500L))
        assertEquals("0.0s", SubtitleSyncHelper.formatSyncOffset(0L))
    }
}
