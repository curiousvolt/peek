package com.example.browser.model

@Suppress("unused")
data class QuickLink(
    val title: String,
    val url: String,
    val description: String = "",
    val isDemoLink: Boolean = false,
)

@Suppress("unused")
data class BookmarkItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Suppress("unused")
data class HistoryItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Suppress("unused")
enum class BrowserMode {
    NORMAL,
    PEEK_MODE, // Auto-intercept taps to open links in Peek Sheet directly
}
