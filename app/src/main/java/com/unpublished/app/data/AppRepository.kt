package com.unpublished.app.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("unpublished_prefs", Context.MODE_PRIVATE)

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }

        packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            val sourcePath = appInfo.publicSourceDir ?: appInfo.sourceDir ?: return@mapNotNull null
            val apkFile = File(sourcePath)
            if (!apkFile.exists() || !apkFile.canRead()) return@mapNotNull null

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val installer = getInstallerPackage(pm, pkg.packageName)

            val installSource = InstallSourceClassifier.classify(
                installerPackageName = installer,
                isSystemApp = isSystem,
                isDebuggable = isDebuggable
            )

            // Skip pure system apps to keep the list clean and fast
            if (installSource == InstallSource.SYSTEM) return@mapNotNull null

            val splitDirs = appInfo.splitPublicSourceDirs ?: appInfo.splitSourceDirs
            val isSplit = !splitDirs.isNullOrEmpty()

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkg.packageName)
            val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }

            AppEntry(
                id = pkg.packageName,
                name = label,
                packageName = pkg.packageName,
                versionName = pkg.versionName?.takeIf { it.isNotBlank() } ?: "1.0",
                versionCode = versionCode,
                apkSizeBytes = apkFile.length(),
                sourceApkPath = sourcePath,
                installSource = installSource,
                isSplitApk = isSplit,
                isSelf = pkg.packageName == context.packageName,
                lastUpdatedTime = pkg.lastUpdateTime,
                icon = icon
            )
        }.sortedWith(
            compareByDescending<AppEntry> { it.lastUpdatedTime }
                .thenBy { it.name.lowercase() }
        )
    }

    suspend fun importPickedApk(uri: Uri): AppEntry? = withContext(Dispatchers.IO) {
        val pickedDir = File(context.cacheDir, "picked_apks").apply { mkdirs() }
        val displayName = queryDisplayName(uri) ?: "custom_${System.currentTimeMillis()}.apk"
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destFile = File(pickedDir, safeName)

        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)

        if (!copied || !destFile.exists()) return@withContext null

        val pm = context.packageManager
        val archiveInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(destFile.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(destFile.absolutePath, 0)
        }

        val appInfo = archiveInfo?.applicationInfo?.apply {
            sourceDir = destFile.absolutePath
            publicSourceDir = destFile.absolutePath
        }

        val label = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
            ?: displayName.removeSuffix(".apk")
        val icon = appInfo?.let { runCatching { pm.getApplicationIcon(it) }.getOrNull() }
        val versionCode = if (archiveInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
        } else {
            1L
        }

        AppEntry(
            id = "file:${destFile.absolutePath}",
            name = label,
            packageName = archiveInfo?.packageName ?: "Local APK file",
            versionName = archiveInfo?.versionName?.takeIf { it.isNotBlank() } ?: "1.0",
            versionCode = versionCode,
            apkSizeBytes = destFile.length(),
            sourceApkPath = destFile.absolutePath,
            installSource = InstallSource.PICKED_FILE,
            isSplitApk = false,
            isSelf = false,
            lastUpdatedTime = System.currentTimeMillis(),
            icon = icon
        )
    }

    fun getPinnedIds(): Set<String> =
        prefs.getStringSet(KEY_PINNED, emptySet())?.toSet() ?: emptySet()

    fun togglePinned(id: String): Set<String> {
        val updated = getPinnedIds().toMutableSet()
        if (!updated.add(id)) updated.remove(id)
        prefs.edit().putStringSet(KEY_PINNED, updated).apply()
        return updated
    }

    fun getHiddenIds(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

    fun toggleHidden(id: String): Set<String> {
        val updated = getHiddenIds().toMutableSet()
        if (!updated.add(id)) updated.remove(id)
        prefs.edit().putStringSet(KEY_HIDDEN, updated).apply()
        return updated
    }

    fun getCustomInstructions(): String? =
        prefs.getString(KEY_CUSTOM_INSTRUCTIONS, null)

    fun saveCustomInstructions(text: String?) {
        if (text.isNullOrBlank()) {
            prefs.edit().remove(KEY_CUSTOM_INSTRUCTIONS).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_INSTRUCTIONS, text).apply()
        }
    }

    private fun getInstallerPackage(pm: PackageManager, packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(packageName)
                info.installingPackageName ?: info.initiatingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    companion object {
        private const val KEY_PINNED = "pinned_app_ids"
        private const val KEY_HIDDEN = "hidden_app_ids"
        private const val KEY_CUSTOM_INSTRUCTIONS = "custom_instructions"
    }
}
