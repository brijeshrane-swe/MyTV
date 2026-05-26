package com.mrappmaker.mytv.browser

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView


class BrowserActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url") ?: "https://www.google.com"

        setContent {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        configureSecureWebView(this)
                        loadUrl(url)
                    }
                }
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureSecureWebView(webView: WebView) {
        with(webView.settings) {
            javaScriptEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        webView.webViewClient = object : WebViewClient() {
            private val adDomains = listOf(
                "adsterra.com", "popads.net", "propellerads.com", 
                "admaven.com", "clksite.com", "histats.com", 
                "google-analytics.com", "doubleclick.net", "onclickads.net",
                "rabbitstream.net", "megacloud.tv", "rapidcloud.cc"
            )

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val urlString = request?.url?.toString() ?: ""
                if (adDomains.any { urlString.contains(it) }) {
                    return WebResourceResponse("text/plain", "utf-8", null)
                }
                return super.shouldInterceptRequest(view, request)
            }
        }
    }
}
