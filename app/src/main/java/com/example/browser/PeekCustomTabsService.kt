package com.example.browser

import android.os.Bundle
import androidx.browser.customtabs.CustomTabsService
import androidx.browser.customtabs.CustomTabsSessionToken

class PeekCustomTabsService : CustomTabsService() {
    override fun warmup(flags: Long): Boolean = true
    override fun newSession(sessionToken: CustomTabsSessionToken): Boolean = true
    override fun mayLaunchUrl(
        sessionToken: CustomTabsSessionToken,
        url: android.net.Uri?,
        extras: Bundle?,
        otherLikelyBundles: MutableList<Bundle>?
    ): Boolean = true
    override fun extraCommand(commandName: String, args: Bundle?): Bundle? = null
    override fun updateVisuals(sessionToken: CustomTabsSessionToken, bundle: Bundle?): Boolean = true
    override fun requestPostMessageChannel(
        sessionToken: CustomTabsSessionToken,
        postMessageOrigin: android.net.Uri
    ): Boolean = true
    override fun postMessage(
        sessionToken: CustomTabsSessionToken,
        message: String,
        extras: Bundle?
    ): Int = CustomTabsService.RESULT_SUCCESS
    override fun validateRelationship(
        sessionToken: CustomTabsSessionToken,
        relation: Int,
        origin: android.net.Uri,
        extras: Bundle?
    ): Boolean = true
    override fun receiveFile(
        sessionToken: CustomTabsSessionToken,
        uri: android.net.Uri,
        purpose: Int,
        extras: Bundle?
    ): Boolean = true
}
