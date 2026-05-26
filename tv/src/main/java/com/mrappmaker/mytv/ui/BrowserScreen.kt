package com.mrappmaker.mytv.ui

import android.annotation.SuppressLint
import android.webkit.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun BrowserScreen(url: String) {
    Box(modifier = Modifier.fillMaxSize()) {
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
