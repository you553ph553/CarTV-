package com.kododake.aabrowser.web

import android.webkit.WebView

object WebViewNavigationHelper {

    fun navigate(webView: WebView, url: String, replaceCurrentEntry: Boolean = false) {
        if (url.isBlank()) return
        webView.loadUrl(url)
    }
}
