package com.unpublished.app.data

import android.graphics.drawable.Drawable

data class AppEntry(
    val id: String,
    val name: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val apkSizeBytes: Long,
    val sourceApkPath: String,
    val installSource: InstallSource,
    val isSplitApk: Boolean,
    val isSelf: Boolean,
    val lastUpdatedTime: Long,
    val icon: Drawable? = null
) {
    val formattedSize: String
        get() = formatBytes(apkSizeBytes)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(java.util.Locale.US, "%.2f GB", gb)
}
