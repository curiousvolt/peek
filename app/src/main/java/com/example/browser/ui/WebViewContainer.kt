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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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

    // Track the URL we actually passed to loadUrl(). Comparing against wv.url would cause
    // spurious reloads after redirects because wv.url changes to the redirected address while
    // our `url` state still holds the original — triggering another loadUrl() on every recompose.
    var loadedUrl by remember { mutableStateOf("") }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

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
                // Disable JS popup windows — reduces popup abuse without breaking normal sites
                javaScriptCanOpenWindowsAutomatically = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                // Remove WebView indicator (; wv) from User-Agent to pass Cloudflare anti-bot checks
                userAgentString = userAgentString.replace("; wv", "")
                loadsImagesAutomatically = true
                // Pre-raster slightly off-screen content to reduce scroll jank
                setOffscreenPreRaster(true)
            }

            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)

            // Raise WebView renderer thread priority for faster first-paint and smoother scrolling
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
            }

            // NOTE: Do NOT call clearCache/clearHistory/clearFormData here.
            // This is a fresh WebView — there is nothing to clear, and doing so deletes the
            // HTTP disk cache that would otherwise speed up revisited pages. Cleanup is handled
            // correctly in the DisposableEffect onDispose block below.

            webViewClient = object : WebViewClient() {

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val reqUrl = request?.url?.toString() ?: return false

                    if (currentIsExceptionDomain(reqUrl)) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, reqUrl.toUri())
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                            return true
                        } catch (_: Exception) { }
                    }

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
                            true
                        }
                    }

                    return false
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                    if (isAdBlockerEnabled && reqUrl != null) {
                        if (adBlockerEngine.isAdOrTracker(reqUrl)) {
                            return adBlockerEngine.createEmptyResponse()
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    currentOnStateUpdate(view?.title, 0, true, view?.canGoBack(), view?.canGoForward())
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    currentOnStateUpdate(view?.title, 100, false, view?.canGoBack(), view?.canGoForward())
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    currentOnStateUpdate(view?.title, newProgress, newProgress < 100, view?.canGoBack(), view?.canGoForward())
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    currentOnStateUpdate(title, null, null, view?.canGoBack(), view?.canGoForward())
                }
            }
        }
    }

    DisposableEffect(webView) {
        onWebViewCreated?.invoke(webView)
        onDispose {
            webView.stopLoading()
            webView.clearCache(true)
            webView.clearHistory()
            webView.clearFormData()
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier.fillMaxSize()
    ) { wv ->
        // Only call loadUrl when the requested URL actually changes — not on every recomposition.
        // We compare against loadedUrl (our own tracking var) rather than wv.url,
        // because wv.url reflects the final redirected address and would differ from the
        // original `url`, causing an infinite reload loop on pages that redirect.
        if (url.isNotEmpty() && url != loadedUrl) {
            loadedUrl = url
            wv.loadUrl(url)
        }
    }
}

