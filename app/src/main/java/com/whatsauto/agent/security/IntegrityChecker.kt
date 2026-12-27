package com.whatsauto.agent.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.whatsauto.agent.BuildConfig
import java.security.MessageDigest
import java.util.Locale

data class IntegrityReport(
    val isTampered: Boolean,
    val signatureValid: Boolean,
    val packageValid: Boolean,
    val clonerDetected: Boolean,
    val currentCertSha256: String?,
    val reasons: List<String>
)

object IntegrityChecker {

    private const val TAG = "MC_SECURITY"
    private val packageSegmentRegex = Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){2,}$")

    fun evaluate(context: Context): IntegrityReport {
        val reasons = mutableListOf<String>()

        val actualPackage = context.packageName
        val expectedPackage = SecurityVault.expectedPackage()
        val packageValid = actualPackage == expectedPackage
        if (!packageValid) {
            reasons.add("Package ID alterado: $actualPackage")
        }

        val filesPath = runCatching { context.filesDir.absolutePath }.getOrDefault("")
        val clonerDetected = isSuspiciousClonerPath(filesPath, expectedPackage)
        if (clonerDetected) {
            reasons.add("Entorno clonado o espacio virtual detectado")
        }

        val currentSha256 = getSigningCertSha256(context)
        if (BuildConfig.DEBUG && currentSha256 != null) {
            Log.i(TAG, "Cert SHA-256 actual: $currentSha256")
        }

        val expectedSha256 = normalizeSha256(BuildConfig.EXPECTED_CERT_SHA256)
        val shouldEnforceSig = BuildConfig.ENFORCE_SIGNATURE &&
            expectedSha256.isNotEmpty() &&
            !expectedSha256.startsWith("PLACEHOLDER")

        val signatureValid = if (shouldEnforceSig) {
            currentSha256 != null && normalizeSha256(currentSha256) == expectedSha256
        } else {
            true
        }
        if (!signatureValid) {
            reasons.add("Firma criptografica no coincide con la original")
        }

        val tampered = !packageValid || clonerDetected || !signatureValid
        return IntegrityReport(
            isTampered = tampered,
            signatureValid = signatureValid,
            packageValid = packageValid,
            clonerDetected = clonerDetected,
            currentCertSha256 = currentSha256,
            reasons = reasons
        )
    }

    fun isTampered(context: Context): Boolean = evaluate(context).isTampered

    internal fun isSuspiciousClonerPath(path: String, expectedPackage: String): Boolean {
        if (path.isBlank()) return false
        val normalized = path.lowercase(Locale.ROOT)
        val clonerSignatures = SecurityVault.clonerSignatures()
        if (clonerSignatures.any { sig -> normalized.contains(sig) }) {
            return true
        }

        val packageSegments = normalized
            .split("/")
            .filter { segment -> packageSegmentRegex.matches(segment) }
            .distinct()

        if (packageSegments.size > 1) {
            return true
        }
        if (packageSegments.size == 1 && packageSegments.first() != expectedPackage.lowercase(Locale.ROOT)) {
            return true
        }
        return false
    }

    internal fun normalizeSha256(raw: String): String =
        raw.replace(":", "").replace(" ", "").trim().uppercase(Locale.ROOT)

    private fun getSigningCertSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo
                val signatures = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory ?: signingInfo?.apkContentsSigners
                }
                signatures?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }

            certBytes?.let { bytes ->
                val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
                digest.joinToString(":") { "%02X".format(it) }
            }
        }.getOrNull()
    }
}
