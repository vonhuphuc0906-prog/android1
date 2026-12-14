package com.example.doan1.activity

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.doan1.R

class MapActivity : AppCompatActivity() {

    private var lat = 10.774731877180198
    private var lng = 106.79835199050349

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        lat = intent.getDoubleExtra("LAT", lat)
        lng = intent.getDoubleExtra("LNG", lng)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Chỉ đường: mở Google Maps
        findViewById<Button>(R.id.btnDirections).setOnClickListener {
            val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (e: Exception) {
                Toast.makeText(this, "Không mở được chỉ đường", Toast.LENGTH_SHORT).show()
            }
        }

        val webView = findViewById<WebView>(R.id.webViewMap)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // Chặn intent:// gây lỗi ERR_UNKNOWN_URL_SCHEME
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val url = request.url.toString()
                return !(url.startsWith("http://") || url.startsWith("https://"))
            }
        }

        // t=h : vệ tinh + tên đường | t=k : vệ tinh thuần | t=m : bản đồ thường
        val html = """
            <html>
            <body style="margin:0;padding:0;">
                <iframe
                    width="100%"
                    height="100%"
                    style="border:0;position:absolute;top:0;left:0;right:0;bottom:0;"
                    src="https://maps.google.com/maps?q=$lat,$lng&z=18&t=h&output=embed">
                </iframe>
            </body>
            </html>
        """.trimIndent()

        webView.loadDataWithBaseURL("https://maps.google.com", html, "text/html", "UTF-8", null)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }
}
