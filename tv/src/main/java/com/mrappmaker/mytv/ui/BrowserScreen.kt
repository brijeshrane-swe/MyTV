package com.mrappmaker.mytv.ui

import android.annotation.SuppressLint
import android.webkit.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun BrowserScreen(url: String) {
    var progress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    configureSecureWebView(this)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress / 100f
                            isLoading = newProgress < 100
                        }
                    }
                    loadUrl(url)
                }
            }
        )

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress },
                color = Color(0xFF00FFCC), // TvExpressiveNeonCyan
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .align(Alignment.TopCenter)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(3.dp),
                        ambientColor = Color(0xFF00FFCC),
                        spotColor = Color(0xFF00FFCC)
                    )
            )
        }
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
