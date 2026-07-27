package com.example.browser.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.net.toUri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.adblock.AdBlockerEngine

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    url: String,
    isAdBlockerEnabled: Boolean,
    adBlockerEngine: AdBlockerEngine,
    isExceptionDomain: (String) -> Boolean,
    onStateUpdate: (title: String?, progress: Int?, isLoading: Boolean?, canGoBack: Boolean?, canGoForward: Boolean?) -> Unit,
    modifier: Modifier = Modifier,
    onWebViewCreated: ((WebView) -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentOnStateUpdate by rememberUpdatedState(onStateUpdate)
    val currentIsExceptionDomain by rememberUpdatedState(isExceptionDomain)

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            // Allow cookies for active session (required for Cloudflare / DDoS "Checking your browser" verification)
            // Privacy is preserved by clearing all cookies on dispose when Peek sheet closes.
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                @Suppress("DEPRECATION")
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                javaScriptCanOpenWindowsAutomatically = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                // Remove WebView indicator (; wv) from User-Agent to pass Cloudflare anti-bot browser checks
                userAgentString = userAgentString.replace("; wv", "")
                loadsImagesAutomatically = true
            }
            
            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
            
            clearCache(true)
            clearHistory()
            clearFormData()

            // Set Custom WebViewClient
            webViewClient = object : WebViewClient() {

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val reqUrl = request?.url?.toString() ?: return false
                    
                    if (currentIsExceptionDomain(reqUrl)) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, reqUrl.toUri())
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                            return true
                        } catch (_: Exception) {
                            // If it fails to open (e.g. app not installed and no browser can handle it), fallback
                        }
                    }
                    
                    // Allow mailto, tel, custom intent schemes, etc. to open outside
                    if ((!reqUrl.startsWith("http://")) && (!reqUrl.startsWith("https://"))) {
                        return try {
                            val intent = if (reqUrl.startsWith("intent://")) {
                                Intent.parseUri(reqUrl, Intent.URI_INTENT_SCHEME)
                            } else {
                                Intent(Intent.ACTION_VIEW, reqUrl.toUri())
                            }
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                            true
                        } catch (_: Exception) {
                            if (reqUrl.startsWith("intent://")) {
                                try {
                                    val parsedIntent = Intent.parseUri(reqUrl, Intent.URI_INTENT_SCHEME)
                                    val fallbackUrl = parsedIntent.getStringExtra("browser_fallback_url")
                                    if (!fallbackUrl.isNullOrEmpty()) {
                                        view?.loadUrl(fallbackUrl)
                                    }
                                } catch (_: Exception) {}
                            }
                            true // Return true to prevent WebView from trying to load unknown scheme internally and showing 'Webpage not available'
                        }
                    }

                    return false // Load inside this webview
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                    if ((isAdBlockerEnabled) && (reqUrl != null)) {
                        if (adBlockerEngine.isAdOrTracker(reqUrl)) {
                            return adBlockerEngine.createEmptyResponse()
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    currentOnStateUpdate(
                        view?.title,
                        0,
                        true,
                        view?.canGoBack(),
                        view?.canGoForward()
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    currentOnStateUpdate(
                        view?.title,
                        100,
                        false,
                        view?.canGoBack(),
                        view?.canGoForward()
                    )
                }
            }

            // Set Custom WebChromeClient
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    currentOnStateUpdate(
                        view?.title,
                        newProgress,
                        newProgress < 100,
                        view?.canGoBack(),
                        view?.canGoForward()
                    )
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    currentOnStateUpdate(
                        title,
                        null,
                        null,
                        view?.canGoBack(),
                        view?.canGoForward()
                    )
                }
            }
        }
    }

    DisposableEffect(webView) {
        onWebViewCreated?.invoke(webView)
        onDispose {
            webView.clearCache(true)
            webView.clearHistory()
            webView.clearFormData()
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier.fillMaxSize()
    ) { wv ->
        // Load URL if changed
        if (wv.url != url && url.isNotEmpty()) {
            wv.loadUrl(url)
        }
    }
}

