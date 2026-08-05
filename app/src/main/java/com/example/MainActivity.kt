package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.browser.ui.MainBrowserScreen
import com.example.browser.viewmodel.BrowserViewModel
import com.example.ui.theme.PeekBrowserTheme
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {
    private val browserViewModel: BrowserViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        browserViewModel.checkPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val intentUrl = intent.dataString
        val callerPackage = referrer?.host ?: intent.getStringExtra(android.provider.Browser.EXTRA_APPLICATION_ID)
        
        if ((intentUrl != null) && (!browserViewModel.shouldIntercept(callerPackage))) {
            val cleanUrl = browserViewModel.cleanUrl(intentUrl)
            val browserIntent = Intent(Intent.ACTION_VIEW, cleanUrl.toUri())
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val fallback = browserViewModel.fallbackBrowser.value
            if (fallback.isNotEmpty()) {
                browserIntent.setPackage(fallback)
            } else {
                browserViewModel.installedBrowsers.value.firstOrNull()?.packageName?.let {
                    browserIntent.setPackage(it)
                }
            }
            try {
                startActivity(browserIntent)
            } catch (_: Exception) {
                startActivity(Intent.createChooser(browserIntent, "Open with..."))
            }
            finish()
            return
        }

        browserViewModel.initUrl(intentUrl)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            window.setBackgroundBlurRadius(80) // Frosted glass blur behind our transparent Activity window
        }

        handleIntent(intent)
        
        setContent {
            val accentColor by browserViewModel.accentColor.collectAsState(initial = "classic")
            PeekBrowserTheme(accentColorName = accentColor) {
                MainBrowserScreen(
                    viewModel = browserViewModel,
                    onClose = { finishAndRemoveTask() },
                    onPopOut = { url, packageName ->
                        val cleanUrl = browserViewModel.cleanUrl(url)
                        val browserIntent = Intent(Intent.ACTION_VIEW, cleanUrl.toUri())
                        browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (packageName != null) {
                            browserIntent.setPackage(packageName)
                            try {
                                startActivity(browserIntent)
                            } catch (_: Exception) {
                                startActivity(Intent.createChooser(browserIntent, "Open with..."))
                            }
                        } else {
                            startActivity(Intent.createChooser(browserIntent, "Open with..."))
                        }
                        finishAndRemoveTask()
                    },
                )
            }
        }
    }
}


