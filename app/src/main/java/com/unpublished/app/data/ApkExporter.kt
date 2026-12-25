package com.unpublished.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ExportedApk(
    val file: File,
    val contentUri: Uri,
    val fileName: String
)

object ApkFileNaming {
    fun buildFileName(appName: String, versionName: String): String {
        val cleanName = appName
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "app" }
            .take(40)

        val cleanVersion = versionName
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .take(20)

        return if (cleanVersion.isNotBlank()) {
            "${cleanName}-v${cleanVersion}.apk"
        } else {
            "${cleanName}.apk"
        }
    }
}

class ApkExporter(private val context: Context) {

    suspend fun exportForSharing(app: AppEntry): ExportedApk = withContext(Dispatchers.IO) {
        val sourceFile = File(app.sourceApkPath)
        require(sourceFile.exists() && sourceFile.canRead()) {
            "APK file is not accessible for ${app.name}"
        }

        val shareDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
        pruneOldExports(shareDir)

        val fileName = ApkFileNaming.buildFileName(app.name, app.versionName)
        val destFile = File(shareDir, fileName)

        if (!destFile.exists() || destFile.length() != sourceFile.length() || destFile.lastModified() < sourceFile.lastModified()) {
            sourceFile.copyTo(destFile, overwrite = true)
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            destFile
        )

        ExportedApk(
            file = destFile,
            contentUri = contentUri,
            fileName = fileName
        )
    }

    private fun pruneOldExports(dir: File, maxFiles: Int = 10) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size > maxFiles) {
            files.drop(maxFiles).forEach { runCatching { it.delete() } }
        }
    }
}
