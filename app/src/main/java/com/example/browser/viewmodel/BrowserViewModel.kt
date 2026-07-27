package com.example.browser.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.adblock.AdBlockerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BrowserAppInfo(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val adBlockerEngine = AdBlockerEngine()

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _title = MutableStateFlow("Loading...")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val _isLoading = MutableStateFlow(value = false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _canGoBack = MutableStateFlow(value = false)
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    private val _isAdBlockerEnabled = MutableStateFlow(true)
    val isAdBlockerEnabled: StateFlow<Boolean> = _isAdBlockerEnabled.asStateFlow()
    
    private val _isSetupMode = MutableStateFlow(false)
    val isSetupMode: StateFlow<Boolean> = _isSetupMode.asStateFlow()

    // Permissions state
    private val _isDefaultBrowser = MutableStateFlow(false)
    val isDefaultBrowser: StateFlow<Boolean> = _isDefaultBrowser.asStateFlow()
    
    private val _hasOverlayPermission = MutableStateFlow(false)
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    // Browser selection state
    private val _installedBrowsers = MutableStateFlow<List<BrowserAppInfo>>(emptyList())
    val installedBrowsers: StateFlow<List<BrowserAppInfo>> = _installedBrowsers.asStateFlow()

    private val sharedPrefs = application.getSharedPreferences("peek_prefs", Context.MODE_PRIVATE)

    private val _fallbackBrowser = MutableStateFlow(sharedPrefs.getString("fallback_browser", "") ?: "")
    val fallbackBrowser: StateFlow<String> = _fallbackBrowser.asStateFlow()

    private val _accentColor = MutableStateFlow(sharedPrefs.getString("accent_color", "classic") ?: "classic")
    val accentColor: StateFlow<String> = _accentColor.asStateFlow()

    fun setAccentColor(accent: String) {
        _accentColor.value = accent
        sharedPrefs.edit { putString("accent_color", accent) }
    }

    @Suppress("unused")
    fun setFallbackBrowser(packageName: String) {
        _fallbackBrowser.value = packageName
        sharedPrefs.edit { putString("fallback_browser", packageName) }
    }

    val knownBrowsers = listOf(
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.opera.browser",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.duckduckgo.mobile.android",
    )

    fun shouldIntercept(callerPackage: String?): Boolean {
        if ((callerPackage != null) && (knownBrowsers.any { callerPackage.contains(it) })) {
            return false
        }
        return true
    }

    private val disabledBrowsers = mutableSetOf<String>().apply {
        addAll(sharedPrefs.getStringSet("disabled_browsers", emptySet()) ?: emptySet())
    }

    init {
        loadInstalledBrowsers()
    }

    fun checkPermissions() {
        val context = getApplication<Application>().applicationContext
        
        // Check overlay
        _hasOverlayPermission.value = Settings.canDrawOverlays(context)
        
        // Check default browser
        val intent = Intent(Intent.ACTION_VIEW, "https://www.google.com".toUri())
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        _isDefaultBrowser.value = resolveInfo?.activityInfo?.packageName == context.packageName
    }

    private fun loadInstalledBrowsers() {
        viewModelScope.launch {
            val browsers = withContext(Dispatchers.IO) {
                val context = getApplication<Application>().applicationContext
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_VIEW, "https://www.google.com".toUri())
                // Use MATCH_ALL to ensure we get all installed browsers, not just the system default
                val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

                resolveInfos.mapNotNull { info ->
                    val packageName = info.activityInfo.packageName
                    if (packageName == context.packageName) return@mapNotNull null
                    val appName = try { info.loadLabel(pm).toString() } catch (_: Exception) { packageName }
                    BrowserAppInfo(
                        packageName = packageName,
                        appName = appName,
                        isEnabled = !disabledBrowsers.contains(packageName)
                    )
                }.distinctBy { it.packageName }
            }
            _installedBrowsers.value = browsers
        }
    }

    fun toggleBrowserEnabled(packageName: String) {
        if (disabledBrowsers.contains(packageName)) {
            disabledBrowsers.remove(packageName)
        } else {
            disabledBrowsers.add(packageName)
        }
        sharedPrefs.edit { putStringSet("disabled_browsers", disabledBrowsers.toSet()) }
        loadInstalledBrowsers() // Refresh list
    }

    // App exception domains that should open in their native apps directly
    val exceptionDomains = listOf(
        "youtube.com",
        "youtu.be",
        "whatsapp.com",
        "wa.me",
        "slack.com",
        "instagram.com",
        "twitter.com",
        "x.com",
        "linkedin.com",
        "reddit.com",
        "facebook.com"
    )

    fun isExceptionDomain(url: String): Boolean {
        val domain = extractDomain(url).lowercase()
        return exceptionDomains.any { domain.contains(it) }
    }

    fun initUrl(intentUrl: String?) {
        checkPermissions()
        if (intentUrl.isNullOrEmpty()) {
            _isSetupMode.value = true
        } else {
            _isSetupMode.value = false
            _url.value = cleanUrl(formatUrl(intentUrl))
            _title.value = extractDomain(_url.value)
        }
    }

    fun updateState(
        newTitle: String? = null,
        newProgress: Int? = null,
        loading: Boolean? = null,
        back: Boolean? = null
    ) {
        newTitle?.let { if (it.isNotEmpty()) _title.value = it }
        newProgress?.let { _progress.value = it }
        loading?.let { _isLoading.value = it }
        back?.let { _canGoBack.value = it }
    }

    fun cleanUrl(url: String): String {
        try {
            val lowerUrl = url.lowercase()
            val skipCleaningKeywords = listOf("unsubscribe", "optout", "opt-out", "verify", "confirm", "newsletter", "login", "signin", "sign-in", "register")
            if (skipCleaningKeywords.any { lowerUrl.contains(it) }) {
                return url
            }

            val uri = url.toUri()
            if (uri.query.isNullOrEmpty()) return url

            val trackingParams = setOf(
                "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
                "fbclid", "gclid", "igshid", "ttclid", "twclid", "wbraid", "gbraid",
                "_gl", "_ga", "mc_cid", "mc_eid", "msclkid", "ref"
            )

            val queryParams = uri.queryParameterNames
            if (queryParams.none { it in trackingParams }) return url

            val builder = uri.buildUpon().clearQuery()
            for (param in queryParams) {
                if (!trackingParams.contains(param)) {
                    for (value in uri.getQueryParameters(param)) {
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            return builder.build().toString()
        } catch (_: Exception) {
            return url
        }
    }

    private fun formatUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        if (trimmed.contains(".") && !trimmed.contains(" ")) return "https://$trimmed"
        return "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
    }

    fun extractDomain(url: String): String {
        return try {
            val uri = url.toUri()
            uri.host?.removePrefix("www.") ?: url
        } catch (_: Exception) {
            url
        }
    }
}

