package com.example.browser.adblock

import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

class AdBlockerEngine {

    val blockedCount = AtomicInteger(0)

    private val adDomains = setOf(
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "google-analytics.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "amazon-adsystem.com",
        "taboola.com",
        "outbrain.com",
        "scorecardresearch.com",
        "chartbeat.com",
        "criteo.com",
        "pubmatic.com",
        "rubiconproject.com",
        "adnxs.com",
        "moatads.com",
        "popads.net",
        "popcash.net",
        "adcolony.com",
        "unityads.unity3d.com",
        "flurry.com",
        "appsflyer.com",
        "adjust.com",
        "branch.io",
        "mixpanel.com",
        "segment.io",
        "hotjar.com",
        "clarity.ms",
        "quantserve.com",
        "zedo.com",
        "adroll.com",
        "bidswitch.net",
        "openx.net",
        "smartadserver.com",
        "adform.net",
        "casalemedia.com",
        "indexww.com",
        "media.net",
        "serving-sys.com",
        "yieldmo.com"
    )

    private val adKeywords = listOf(
        "/adserver/",
        "/pagead/",
        "/ads/",
        "/ad_frame",
        "ad_type=",
        "ad_slot=",
        "ad_system",
        "adservice",
        "/google-analytics/",
        "facebook.com/tr/?",
        "analytics.js",
        "gtag/js",
        "pixel.gif",
        "telemetry",
        "tracking_code"
    )

    fun isAdOrTracker(url: String): Boolean {
        if (url.isEmpty() || url.startsWith("data:") || url.startsWith("blob:")) return false

        val lowerUrl = url.lowercase()

        // Check exact domain or subdomain match
        try {
            val uriHost = android.net.Uri.parse(url).host?.lowercase() ?: ""
            if (uriHost.isNotEmpty()) {
                for (domain in adDomains) {
                    if (uriHost == domain || uriHost.endsWith(".$domain")) {
                        blockedCount.incrementAndGet()
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore parse exceptions
        }

        // Check path keywords
        for (keyword in adKeywords) {
            if (lowerUrl.contains(keyword)) {
                blockedCount.incrementAndGet()
                return true
            }
        }

        return false
    }

    fun createEmptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream("".toByteArray())
        )
    }

    fun resetStats() {
        blockedCount.set(0)
    }
}
