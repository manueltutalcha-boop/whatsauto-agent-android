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

    @Volatile
    private var cachedValidReport: IntegrityReport? = null

    fun evaluate(context: Context): IntegrityReport {
        cachedValidReport?.let { return it }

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

        val allCertSha256 = getSigningCertSha256List(context)
        val primarySha256 = allCertSha256.firstOrNull()
        if (BuildConfig.DEBUG && primarySha256 != null) {
            Log.i(TAG, "Cert SHA-256 actual: $primarySha256")
        }

        val vaultSha256 = normalizeSha256(SecurityVault.expectedCertSha256())
        val shouldEnforceSig = BuildConfig.ENFORCE_SIGNATURE &&
            vaultSha256.isNotEmpty() &&
            !vaultSha256.startsWith("PLACEHOLDER")

        val signatureValid = if (shouldEnforceSig) {
            allCertSha256.any { normalizeSha256(it) == vaultSha256 }
        } else {
            true
        }
        if (!signatureValid) {
            reasons.add("Firma criptografica no coincide con la original")
        }

        val tampered = !packageValid || clonerDetected || !signatureValid
        val report = IntegrityReport(
            isTampered = tampered,
            signatureValid = signatureValid,
            packageValid = packageValid,
            clonerDetected = clonerDetected,
            currentCertSha256 = primarySha256,
            reasons = reasons
        )

        if (!tampered && primarySha256 != null) {
            cachedValidReport = report
        }
        return report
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

    private fun getSigningCertSha256List(context: Context): List<String> {
        return runCatching {
            val pm = context.packageManager
            val certByteArrays: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo
                val signers = buildList {
                    signingInfo?.apkContentsSigners?.let { addAll(it) }
                    signingInfo?.signingCertificateHistory?.let { addAll(it) }
                }
                signers.map { it.toByteArray() }
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                info.signatures?.map { it.toByteArray() }.orEmpty()
            }

            certByteArrays.map { bytes ->
                val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
                digest.joinToString(":") { "%02X".format(it) }
            }.distinct()
        }.getOrDefault(emptyList())
    }
}
