package com.whatsauto.agent.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

object ApkDownloaderInstaller {

    fun downloadAndInstall(context: Context, release: ReleaseUpdateInfo) {
        val apkUrl = release.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            openReleaseInBrowser(context, release.htmlUrl)
            return
        }

        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (downloadManager == null) {
            openReleaseInBrowser(context, release.htmlUrl.ifBlank { apkUrl })
            return
        }

        val safeTag = release.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val fileName = "MC-AutoAgent-$safeTag.apk"

        val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (downloadsDir == null) {
            openReleaseInBrowser(context, release.htmlUrl.ifBlank { apkUrl })
            return
        }

        val targetFile = File(downloadsDir, fileName)
        if (targetFile.exists()) {
            runCatching { targetFile.delete() }
        }

        val request = runCatching {
            DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("MC AutoAgent ${release.tagName}")
                .setDescription("Descargando actualizacion oficial...")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
        }.getOrNull()

        if (request == null) {
            openReleaseInBrowser(context, release.htmlUrl.ifBlank { apkUrl })
            return
        }

        val downloadId = runCatching { downloadManager.enqueue(request) }.getOrNull()
        if (downloadId == null) {
            openReleaseInBrowser(context, release.htmlUrl.ifBlank { apkUrl })
            return
        }

        Toast.makeText(
            appContext,
            "Descargando MC AutoAgent ${release.tagName}...",
            Toast.LENGTH_SHORT
        ).show()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val completedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (completedId != downloadId) return

                runCatching { appContext.unregisterReceiver(this) }

                val success = isDownloadSuccessful(downloadManager, downloadId)
                if (success && targetFile.exists()) {
                    launchApkInstaller(appContext, targetFile, release.htmlUrl.ifBlank { apkUrl })
                } else {
                    Toast.makeText(
                        appContext,
                        "No se pudo completar la descarga automatica. Abriendo GitHub...",
                        Toast.LENGTH_LONG
                    ).show()
                    openReleaseInBrowser(appContext, release.htmlUrl.ifBlank { apkUrl })
                }
            }
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun isDownloadSuccessful(downloadManager: DownloadManager, downloadId: Long): Boolean {
        val query = DownloadManager.Query().setFilterById(downloadId)
        downloadManager.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                if (statusIndex >= 0) {
                    return cursor.getInt(statusIndex) == DownloadManager.STATUS_SUCCESSFUL
                }
            }
        }
        return false
    }

    private fun launchApkInstaller(context: Context, apkFile: File, fallbackUrl: String) {
        val installed = runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }.isSuccess

        if (!installed) {
            openReleaseInBrowser(context, fallbackUrl)
        }
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
