package com.cinemahub.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIntegrityGuardTest {

    @Test
    fun `debug builds are never blocked even if debugger is attached or signatures are empty`() {
        assertFalse(
            AppIntegrityGuard.shouldBlockReleaseExecution(
                isDebugBuild = true,
                isDebuggerAttached = true,
                signingFingerprints = emptyList()
            )
        )
    }

    @Test
    fun `release build with valid signature and no debugger runs cleanly`() {
        assertFalse(
            AppIntegrityGuard.shouldBlockReleaseExecution(
                isDebugBuild = false,
                isDebuggerAttached = false,
                signingFingerprints = listOf("AA:BB:CC")
            )
        )
    }

    @Test
    fun `release build blocks execution when debugger is attached`() {
        assertTrue(
            AppIntegrityGuard.shouldBlockReleaseExecution(
                isDebugBuild = false,
                isDebuggerAttached = true,
                signingFingerprints = listOf("AA:BB:CC")
            )
        )
    }

    @Test
    fun `release build blocks execution when signing certificates are missing`() {
        assertTrue(
            AppIntegrityGuard.shouldBlockReleaseExecution(
                isDebugBuild = false,
                isDebuggerAttached = false,
                signingFingerprints = emptyList()
            )
        )
    }

    @Test
    fun `formatSha256Fingerprint produces uppercase colon-separated digest`() {
        val digest = AppIntegrityGuard.formatSha256Fingerprint("cinestream-cert".toByteArray())
        assertEquals(64 + 31, digest.length)
        assertTrue(digest.matches(Regex("^([0-9A-F]{2}:){31}[0-9A-F]{2}$")))
        assertEquals("", AppIntegrityGuard.formatSha256Fingerprint(ByteArray(0)))
    }
}
