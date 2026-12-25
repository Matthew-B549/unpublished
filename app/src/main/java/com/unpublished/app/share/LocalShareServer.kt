package com.unpublished.app.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import com.unpublished.app.data.AppEntry
import com.unpublished.app.data.ExportedApk
import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLEncoder

class LocalShareServer(
    private val app: AppEntry,
    private val apkFile: File,
    private val fileName: String,
    private val customInstructions: String?,
    private val iconPngBytes: ByteArray?,
    private val onDownloadStarted: () -> Unit,
    port: Int = 0
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri ?: "/"
        return when {
            uri == "/" || uri == "/index.html" -> {
                val encodedFile = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
                val html = InstructionTemplates.buildLandingPageHtml(
                    appName = app.name,
                    versionName = app.versionName,
                    sizeText = app.formattedSize,
                    fileName = fileName,
                    downloadPath = "/download/$encodedFile",
                    hasIcon = iconPngBytes != null,
                    customNote = customInstructions
                )
                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
            }

            uri == "/icon.png" && iconPngBytes != null -> {
                newFixedLengthResponse(
                    Response.Status.OK,
                    "image/png",
                    ByteArrayInputStream(iconPngBytes),
                    iconPngBytes.size.toLong()
                )
            }

            uri.startsWith("/download/") -> {
                if (!apkFile.exists() || !apkFile.canRead()) {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "APK not found")
                } else {
                    onDownloadStarted()
                    val stream = FileInputStream(apkFile)
                    newFixedLengthResponse(
                        Response.Status.OK,
                        "application/vnd.android.package-archive",
                        stream,
                        apkFile.length()
                    ).apply {
                        addHeader("Content-Disposition", "attachment; filename=\"$fileName\"")
                        addHeader("Cache-Control", "no-store")
                    }
                }
            }

            else -> {
                newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            }
        }
    }

    companion object {
        fun drawableToPngBytes(drawable: Drawable?, sizePx: Int = 192): ByteArray? {
            if (drawable == null) return null
            return runCatching {
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                bitmap.recycle()
                out.toByteArray()
            }.getOrNull()
        }
    }
}

object ShareIntentHelper {

    fun copyInstructionsToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Install instructions", text))
    }

    fun launchApkShare(
        context: Context,
        app: AppEntry,
        exportedApk: ExportedApk,
        instructions: String,
        autoCopyInstructions: Boolean = true
    ) {
        if (autoCopyInstructions) {
            copyInstructionsToClipboard(context, instructions)
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, exportedApk.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "Install ${app.name} (v${app.versionName})")
            putExtra(Intent.EXTRA_TEXT, instructions)
            clipData = ClipData.newUri(context.contentResolver, exportedApk.fileName, exportedApk.contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share ${app.name} APK")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun launchInstructionsOnlyShare(context: Context, app: AppEntry, instructions: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "How to install ${app.name}")
            putExtra(Intent.EXTRA_TEXT, instructions)
        }
        val chooser = Intent.createChooser(intent, "Share install instructions")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
