package com.unpublished.app.share

object InstructionTemplates {

    const val PLACEHOLDER_APP_NAME = "{app_name}"
    const val PLACEHOLDER_VERSION = "{version}"
    const val PLACEHOLDER_FILE_NAME = "{file_name}"

    val DEFAULT_TEMPLATE: String = """
        Here is {app_name} (v{version}) — file: {file_name}

        How to install on Android:
        1. Download and tap {file_name} to open it.
        2. If Android asks, tap Settings -> enable "Allow from this source", then go back.
        3. Tap Install.
        4. If Play Protect warns that the app is unrecognized (since it's unpublished), tap "More details" -> "Install anyway".
    """.trimIndent()

    fun buildPlainText(
        appName: String,
        versionName: String,
        fileName: String,
        customTemplate: String? = null
    ): String {
        val template = customTemplate?.takeIf { it.isNotBlank() } ?: DEFAULT_TEMPLATE
        return template
            .replace(PLACEHOLDER_APP_NAME, appName)
            .replace(PLACEHOLDER_VERSION, versionName)
            .replace(PLACEHOLDER_FILE_NAME, fileName)
    }

    fun escapeHtml(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
    }

    fun buildLandingPageHtml(
        appName: String,
        versionName: String,
        sizeText: String,
        fileName: String,
        downloadPath: String,
        hasIcon: Boolean,
        customNote: String? = null
    ): String {
        val safeName = escapeHtml(appName)
        val safeVersion = escapeHtml(versionName)
        val safeSize = escapeHtml(sizeText)
        val safeFile = escapeHtml(fileName)
        val safeDownloadPath = escapeHtml(downloadPath)

        val iconHtml = if (hasIcon) {
            """<img class="icon" src="/icon.png" alt="$safeName icon" />"""
        } else {
            """<div class="icon fallback">${escapeHtml(appName.take(1).uppercase())}</div>"""
        }

        val customBlock = if (!customNote.isNullOrBlank()) {
            val formatted = escapeHtml(
                buildPlainText(appName, versionName, fileName, customNote)
            ).replace("\n", "<br/>")
            """
            <div class="card">
              <h2>Install Instructions</h2>
              <p class="custom-note">$formatted</p>
            </div>
            """.trimIndent()
        } else {
            """
            <div class="card">
              <h2>How to Install on Android</h2>
              <ol class="steps">
                <li>Tap <strong>Download APK</strong> above and wait for <code>$safeFile</code> to finish downloading.</li>
                <li>Open the downloaded file from your browser's Downloads bar or notifications.</li>
                <li>If prompted, tap <strong>Settings</strong> &rarr; toggle on <strong>Allow from this source</strong>, then go back.</li>
                <li>Tap <strong>Install</strong>.</li>
                <li>If Google Play Protect mentions an unrecognized app (normal for unpublished apps), tap <strong>More details</strong> &rarr; <strong>Install anyway</strong>.</li>
              </ol>
            </div>
            """.trimIndent()
        }

        return """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <title>$safeName — Unpublished</title>
              <style>
                :root { color-scheme: dark; }
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                  background: #0f1115;
                  color: #f3f4f6;
                  display: flex;
                  justify-content: center;
                  padding: 24px 16px 48px;
                }
                .wrap { width: 100%; max-width: 460px; }
                .hero {
                  background: #171a21;
                  border: 1px solid #262b36;
                  border-radius: 20px;
                  padding: 24px;
                  text-align: center;
                  margin-bottom: 16px;
                }
                .icon {
                  width: 80px;
                  height: 80px;
                  border-radius: 20px;
                  object-fit: cover;
                  margin: 0 auto 14px;
                  display: block;
                  box-shadow: 0 8px 24px rgba(0,0,0,0.4);
                }
                .icon.fallback {
                  background: #10b981;
                  color: #06281e;
                  font-size: 36px;
                  font-weight: 700;
                  line-height: 80px;
                }
                h1 { margin: 0 0 6px; font-size: 24px; }
                .meta { color: #9ca3af; font-size: 14px; margin-bottom: 20px; }
                .btn {
                  display: block;
                  width: 100%;
                  padding: 15px 20px;
                  border-radius: 14px;
                  background: #34d399;
                  color: #06281e;
                  font-weight: 700;
                  font-size: 16px;
                  text-decoration: none;
                  text-align: center;
                }
                .btn:active { opacity: 0.9; }
                .file-tag {
                  margin-top: 10px;
                  font-size: 12px;
                  color: #6b7280;
                  word-break: break-all;
                }
                .card {
                  background: #171a21;
                  border: 1px solid #262b36;
                  border-radius: 20px;
                  padding: 20px 22px;
                }
                h2 { margin: 0 0 12px; font-size: 16px; color: #e5e7eb; }
                .steps {
                  margin: 0;
                  padding-left: 20px;
                  color: #d1d5db;
                  line-height: 1.55;
                  font-size: 14px;
                }
                .steps li { margin-bottom: 10px; }
                .custom-note {
                  margin: 0;
                  color: #d1d5db;
                  line-height: 1.6;
                  font-size: 14px;
                }
                code {
                  background: #0f1115;
                  padding: 2px 6px;
                  border-radius: 6px;
                  font-size: 12px;
                }
                .footer {
                  text-align: center;
                  margin-top: 18px;
                  font-size: 12px;
                  color: #6b7280;
                }
              </style>
            </head>
            <body>
              <div class="wrap">
                <div class="hero">
                  $iconHtml
                  <h1>$safeName</h1>
                  <div class="meta">Version $safeVersion &middot; $safeSize</div>
                  <a class="btn" href="$safeDownloadPath">Download APK</a>
                  <div class="file-tag">$safeFile</div>
                </div>
                $customBlock
                <div class="footer">Shared directly from device via Unpublished</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
