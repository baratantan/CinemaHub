package com.cinemahub.app.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.os.Debug
import java.security.MessageDigest

data class IntegrityReport(
    val isDebugBuild: Boolean,
    val isDebuggerAttached: Boolean,
    val signingFingerprints: List<String>,
    val shouldBlockExecution: Boolean
)

object AppIntegrityGuard {

    fun evaluate(context: Context): IntegrityReport {
        val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isDebuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val fingerprints = extractSigningFingerprints(context)
        return IntegrityReport(
            isDebugBuild = isDebugBuild,
            isDebuggerAttached = isDebuggerAttached,
            signingFingerprints = fingerprints,
            shouldBlockExecution = shouldBlockReleaseExecution(
                isDebugBuild = isDebugBuild,
                isDebuggerAttached = isDebuggerAttached,
                signingFingerprints = fingerprints
            )
        )
    }

    internal fun shouldBlockReleaseExecution(
        isDebugBuild: Boolean,
        isDebuggerAttached: Boolean,
        signingFingerprints: List<String>
    ): Boolean {
        if (isDebugBuild) return false
        return isDebuggerAttached || signingFingerprints.isEmpty()
    }

    internal fun formatSha256Fingerprint(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(separator = ":") { byte ->
            "%02X".format(byte.toInt() and 0xFF)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSigningFingerprints(context: Context): List<String> = runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            if (signingInfo == null) {
                null
            } else if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES).signatures
        }
        signatures
            ?.mapNotNull { sig ->
                formatSha256Fingerprint(sig.toByteArray()).takeIf(String::isNotBlank)
            }
            .orEmpty()
    }.getOrDefault(emptyList())
}
