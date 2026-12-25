package com.unpublished.app

import com.unpublished.app.data.ApkFileNaming
import com.unpublished.app.data.InstallSource
import com.unpublished.app.data.InstallSourceClassifier
import com.unpublished.app.data.formatBytes
import com.unpublished.app.share.InstructionTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnpublishedUnitTest {

    @Test
    fun classifiesPlayStoreAppsAsNonCustom() {
        val result = InstallSourceClassifier.classify(
            installerPackageName = "com.android.vending",
            isSystemApp = false,
            isDebuggable = false
        )
        assertEquals(InstallSource.PLAY_STORE, result)
        assertFalse(result.isCustom)
    }

    @Test
    fun classifiesAdbAndDebugAppsAsCustom() {
        val adbResult = InstallSourceClassifier.classify(
            installerPackageName = null,
            isSystemApp = false,
            isDebuggable = false
        )
        assertEquals(InstallSource.ADB_OR_DEBUG, adbResult)
        assertTrue(adbResult.isCustom)

        val debugResult = InstallSourceClassifier.classify(
            installerPackageName = "com.android.vending",
            isSystemApp = false,
            isDebuggable = true
        )
        assertEquals(InstallSource.ADB_OR_DEBUG, debugResult)
        assertTrue(debugResult.isCustom)
    }

    @Test
    fun classifiesPackageInstallerSideloadsAsCustom() {
        val result = InstallSourceClassifier.classify(
            installerPackageName = "com.google.android.packageinstaller",
            isSystemApp = false,
            isDebuggable = false
        )
        assertEquals(InstallSource.SIDELOADED, result)
        assertTrue(result.isCustom)
    }

    @Test
    fun classifiesSystemAppsAsNonCustom() {
        val result = InstallSourceClassifier.classify(
            installerPackageName = null,
            isSystemApp = true,
            isDebuggable = false
        )
        assertEquals(InstallSource.SYSTEM, result)
        assertFalse(result.isCustom)
    }

    @Test
    fun sanitizesApkFileName() {
        assertEquals(
            "My_Cool_App_Beta-v1.2.0.apk",
            ApkFileNaming.buildFileName("My Cool App (Beta)!", "v1.2.0")
        )
        assertEquals(
            "Unpublished-v1.0.apk",
            ApkFileNaming.buildFileName("Unpublished", "1.0")
        )
    }

    @Test
    fun formatsBytesHumanReadably() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 KB", formatBytes(512 * 1024L))
        assertEquals("4.5 MB", formatBytes((4.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun rendersPlainTextAndEscapedHtmlInstructions() {
        val plain = InstructionTemplates.buildPlainText(
            appName = "Unpublished",
            versionName = "1.0.0",
            fileName = "Unpublished-v1.0.0.apk"
        )
        assertTrue(plain.contains("Unpublished (v1.0.0)"))
        assertTrue(plain.contains("Unpublished-v1.0.0.apk"))
        assertTrue(plain.contains("Allow from this source"))

        val html = InstructionTemplates.buildLandingPageHtml(
            appName = "Test <App> & Co",
            versionName = "2.0",
            sizeText = "3.2 MB",
            fileName = "Test_App-v2.0.apk",
            downloadPath = "/download/Test_App-v2.0.apk",
            hasIcon = true
        )
        assertTrue(html.contains("Test &lt;App&gt; &amp; Co"))
        assertTrue(html.contains("href=\"/download/Test_App-v2.0.apk\""))
        assertTrue(html.contains("src=\"/icon.png\""))
    }
}
