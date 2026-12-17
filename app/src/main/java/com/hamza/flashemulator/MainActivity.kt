package com.hamza.flashemulator

import android.app.Activity
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var status: TextView
    private var pageReady = false
    private var gamePending = false
    private val cacheGame by lazy { File(cacheDir, "game.swf") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        status = TextView(this).apply {
            text = "Flash Emulator"
            gravity = Gravity.CENTER
            textSize = 20f
        }
        val button = Button(this).apply {
            text = "اختيار لعبة SWF"
            setOnClickListener { openFilePicker() }
        }
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webChromeClient = WebChromeClient()
            webViewClient = createLocalContentClient()
        }

        layout.addView(status)
        layout.addView(button)
        layout.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
        webView.loadUrl(APP_URL)
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, PICK_SWF_REQUEST)
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_SWF_REQUEST || resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        try {
            val name = copySwfToCache(uri)
            status.text = "اللعبة: $name"
            gamePending = true
            loadPendingGame()
        } catch (e: IOException) {
            showFileError(e)
        } catch (e: IllegalArgumentException) {
            showFileError(e)
        } catch (e: SecurityException) {
            showFileError(e)
        }
    }

    private fun copySwfToCache(uri: Uri): String {
        val name = queryDisplayName(uri)
        require(name.substringAfterLast('.', "").equals("swf", ignoreCase = true)) {
            "اختر ملفاً بامتداد SWF"
        }
        val input = contentResolver.openInputStream(uri)
            ?: throw IOException("لا يمكن قراءة الملف")
        input.use { source ->
            FileOutputStream(cacheGame, false).use { target ->
                source.copyTo(target)
            }
        }
        return name
    }

    private fun queryDisplayName(uri: Uri): String {
        var name = "game.swf"
        val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = it.getString(index) ?: name
            }
        }
        return name
    }

    private fun loadPendingGame() {
        if (!pageReady || !gamePending) return
        webView.evaluateJavascript("window.loadSwfFromApp()", null)
        gamePending = false
    }

    private fun createLocalContentClient() = object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest
        ): WebResourceResponse {
            val uri = request.url
            if (uri.scheme != "https" || uri.host != APP_HOST) {
                return notFoundResponse()
            }

            if (uri.path == GAME_PATH) {
                if (!cacheGame.isFile) return notFoundResponse()
                return WebResourceResponse(
                    "application/x-shockwave-flash",
                    null,
                    cacheGame.inputStream()
                )
            }

            val path = uri.path ?: return notFoundResponse()
            if (!path.startsWith(ASSET_PREFIX) ||
                path.split('/').any { it == "." || it == ".." }
            ) {
                return notFoundResponse()
            }
            val assetPath = path.removePrefix(ASSET_PREFIX)
            return try {
                WebResourceResponse(
                    mimeTypeFor(assetPath),
                    if (assetPath.endsWith(".html") || assetPath.endsWith(".js")) "UTF-8" else null,
                    assets.open(assetPath)
                )
            } catch (_: FileNotFoundException) {
                notFoundResponse()
            }
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            if (url == APP_URL) {
                pageReady = true
                loadPendingGame()
            }
        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest
        ): Boolean = request.url.host != APP_HOST
    }

    private fun mimeTypeFor(path: String): String = when {
        path.endsWith(".html") -> "text/html"
        path.endsWith(".js") -> "application/javascript"
        path.endsWith(".wasm") -> "application/wasm"
        path.endsWith(".map") || path.endsWith(".json") -> "application/json"
        else -> "application/octet-stream"
    }

    private fun notFoundResponse() = WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

    private fun showFileError(error: Exception) {
        Toast.makeText(
            this,
            error.message ?: "حدث خطأ في فتح الملف",
            Toast.LENGTH_LONG
        ).show()
    }

    private companion object {
        const val PICK_SWF_REQUEST = 100
        const val APP_HOST = "appassets.androidplatform.net"
        const val APP_URL = "https://$APP_HOST/assets/index.html"
        const val ASSET_PREFIX = "/assets/"
        const val GAME_PATH = "/game.swf"
    }
}
