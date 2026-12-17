
package com.hamza.flashemulator

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL

        status = TextView(this)
        status.text = "Flash Emulator"
        status.gravity = Gravity.CENTER
        status.textSize = 20f

        val button = Button(this)
        button.text = "اختيار لعبة SWF"
        button.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.type = "*/*"
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(intent, 100)
        }

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.webChromeClient = WebChromeClient()

        layout.addView(status)
        layout.addView(button)
        layout.addView(webView, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(layout)
        webView.loadUrl("file:///android_asset/index.html")
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return

            try {
                val file = File(cacheDir, "game.swf")
                contentResolver.openInputStream(uri).use { input ->
                    FileOutputStream(file).use { output ->
                        input?.copyTo(output)
                    }
                }

                status.text = "تم اختيار اللعبة"
                Toast.makeText(this, "تم اختيار ملف SWF", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this, "حدث خطأ في فتح الملف", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
