package com.unpublished.app.data

enum class InstallSource(val label: String, val isCustom: Boolean) {
    ADB_OR_DEBUG("Dev / ADB", true),
    SIDELOADED("Sideloaded", true),
    PICKED_FILE("APK File", true),
    PLAY_STORE("Play Store", false),
    OTHER_STORE("App Store", false),
    SYSTEM("System", false),
}

object InstallSourceClassifier {
    private val PLAY_STORE_PACKAGES = setOf(
        "com.android.vending",
        "com.google.android.feedback"
    )

    private val OTHER_STORE_PACKAGES = setOf(
        "com.sec.android.app.samsungapps",
        "com.amazon.venezia",
        "com.huawei.appmarket",
        "com.xiaomi.mipicks",
        "com.oppo.market",
        "com.heytap.market",
        "com.vivo.appstore",
        "com.oneplus.market",
        "com.aura.oobe.samsung",
        "com.aura.oobe.att",
        "com.aura.oobe.verizon",
        "com.dti.att",
        "com.dti.samsung"
    )

    private val ADB_INSTALLERS = setOf(
        "com.android.shell",
        "com.google.android.packageinstaller.adb"
    )

    fun classify(
        installerPackageName: String?,
        isSystemApp: Boolean,
        isDebuggable: Boolean
    ): InstallSource {
        if (isDebuggable) {
            return InstallSource.ADB_OR_DEBUG
        }
        if (installerPackageName in PLAY_STORE_PACKAGES) {
            return InstallSource.PLAY_STORE
        }
        if (installerPackageName in OTHER_STORE_PACKAGES) {
            return InstallSource.OTHER_STORE
        }
        if (isSystemApp) {
            return InstallSource.SYSTEM
        }
        if (installerPackageName.isNullOrBlank() || installerPackageName in ADB_INSTALLERS) {
            return InstallSource.ADB_OR_DEBUG
        }
        return InstallSource.SIDELOADED
    }
}
