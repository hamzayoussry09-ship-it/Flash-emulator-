package com.hamza.flashemulator

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.net.Uri
import android.database.Cursor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var status: TextView
    private val pickSwfCode = 1001
    private var gameLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
        }

        val header = TextView(this).apply {
            text = "Flash Emulator  •  v0.1.0"
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
        }
        status = TextView(this).apply {
            text = "اختر لعبة SWF من جهازك"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(8, 6, 8, 10)
        }
        val choose = Button(this).apply {
            text = "اختيار ملف SWF"
            setOnClickListener { openFilePicker() }
        }

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        page.addView(header)
        page.addView(status)
        page.addView(choose)
        page.addView(webView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(page)

        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, pickSwfCode)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickSwfCode || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val file = copyToCache(uri)
            status.text = "اللعبة: ${file.name}"
            val safeName = file.name.replace("\\", "").replace("'", "")
            webView.evaluateJavascript("window.loadSwfFromApp && window.loadSwfFromApp('$safeName');", null)
        } catch (e: Exception) {
            Toast.makeText(this, "تعذّر فتح الملف: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun copyToCache(uri: Uri): File {
        val name = queryName(uri).ifBlank { "game.swf" }
        require(name.lowercase().endsWith(".swf")) { "اختر ملفاً بامتداد SWF" }
        val target = File(cacheDir, name)
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "لا يمكن قراءة الملف" }
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        return target
    }

    private fun queryName(uri: Uri): String {
        var result = "game.swf"
        val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) result = it.getString(index) ?: result
            }
        }
        return result
    }
}
