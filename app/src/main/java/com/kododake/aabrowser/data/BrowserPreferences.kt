package com.kododake.aabrowser.data

import android.content.Context
import android.net.Uri
import com.kododake.aabrowser.bookmarks.BookmarkUrlFormatter
import com.kododake.aabrowser.model.AppThemeMode
import com.kododake.aabrowser.model.UserAgentProfile
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedBookmark(
    val url: String,
    val title: String
)

@Serializable
data class StartPageShortcut(
    val slot: Int,
    val title: String,
    val url: String
)

object BrowserPreferences {
    private const val PREF_NAME = "aabrowser_prefs"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    private const val KEY_START_SLOTS = "start_page_slots_json"
    private const val KEY_HOME_PAGE = "home_page"
    private const val KEY_DESKTOP_MODE = "desktop_mode"
    private const val KEY_DRM_L3 = "drm_l3_enforcer"
    private const val KEY_SCALE_PERCENT = "global_scale_percent"
    private const val KEY_UA_PROFILE = "ua_profile"
    private const val KEY_CUSTOM_UA = "custom_ua"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ALLOWED_CLEARTEXT = "allowed_cleartext_hosts"
    private const val KEY_LAST_URL = "last_url"
    private const val KEY_OPEN_TABS = "open_tabs_json"

    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
            lower.startsWith("about:") || lower.startsWith("file:") -> trimmed
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
    }

    fun getBookmarks(context: Context): List<SavedBookmark> {
        val raw = prefs(context).getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks()
        return runCatching { json.decodeFromString<List<SavedBookmark>>(raw) }
            .getOrElse { defaultBookmarks() }
    }

    private fun defaultBookmarks(): List<SavedBookmark> = listOf(
        SavedBookmark(url = "https://www.google.com", title = "Google"),
        SavedBookmark(url = "https://www.youtube.com", title = "YouTube"),
        SavedBookmark(url = "https://duckduckgo.com", title = "DuckDuckGo"),
        SavedBookmark(url = "https://www.wikipedia.org", title = "Wikipedia")
    )

    fun addBookmark(context: Context, url: String, title: String? = null): Boolean {
        val normalized = normalizeUrl(url)
        if (!BookmarkUrlFormatter.isActiveWebsiteUrl(normalized)) return false
        val current = getBookmarks(context).toMutableList()
        if (current.any { it.url.equals(normalized, ignoreCase = true) }) {
            return false
        }
        val cleanTitle = title?.takeIf { it.isNotBlank() }
            ?: BookmarkUrlFormatter.displayTitleForUrl(normalized)
        current.add(0, SavedBookmark(url = normalized, title = cleanTitle))
        prefs(context).edit().putString(KEY_BOOKMARKS, json.encodeToString(current)).apply()
        return true
    }

    fun removeBookmark(context: Context, url: String): Boolean {
        val current = getBookmarks(context).toMutableList()
        val removed = current.removeAll { it.url.equals(url, ignoreCase = true) }
        if (removed) {
            prefs(context).edit().putString(KEY_BOOKMARKS, json.encodeToString(current)).apply()
        }
        return removed
    }

    fun isBookmarked(context: Context, url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return getBookmarks(context).any { it.url.equals(url, ignoreCase = true) }
    }

    fun getStartPageShortcuts(context: Context): List<StartPageShortcut> {
        val raw = prefs(context).getString(KEY_START_SLOTS, null) ?: return defaultShortcuts()
        return runCatching { json.decodeFromString<List<StartPageShortcut>>(raw) }
            .getOrElse { defaultShortcuts() }
    }

    private fun defaultShortcuts(): List<StartPageShortcut> = listOf(
        StartPageShortcut(0, "Google", "https://www.google.com"),
        StartPageShortcut(1, "YouTube", "https://www.youtube.com"),
        StartPageShortcut(2, "DuckDuckGo", "https://duckduckgo.com"),
        StartPageShortcut(3, "Wikipedia", "https://www.wikipedia.org"),
        StartPageShortcut(4, "OpenStreetMap", "https://www.openstreetmap.org"),
        StartPageShortcut(5, "Radio France", "https://www.radiofrance.fr")
    )

    fun saveStartPageShortcut(context: Context, slot: Int, title: String, url: String) {
        val normalized = normalizeUrl(url)
        if (!BookmarkUrlFormatter.isActiveWebsiteUrl(normalized)) return
        val list = getStartPageShortcuts(context).filterNot { it.slot == slot }.toMutableList()
        list.add(
            StartPageShortcut(
                slot = slot,
                title = title.ifBlank { BookmarkUrlFormatter.displayTitleForUrl(normalized) },
                url = normalized
            )
        )
        list.sortBy { it.slot }
        prefs(context).edit().putString(KEY_START_SLOTS, json.encodeToString(list)).apply()
    }

    fun removeStartPageShortcut(context: Context, slot: Int) {
        val list = getStartPageShortcuts(context).filterNot { it.slot == slot }
        prefs(context).edit().putString(KEY_START_SLOTS, json.encodeToString(list)).apply()
    }

    fun getHomePage(context: Context): String =
        prefs(context).getString(KEY_HOME_PAGE, "") ?: ""

    fun setHomePage(context: Context, url: String) {
        prefs(context).edit().putString(KEY_HOME_PAGE, url.trim()).apply()
    }

    fun getLastUrl(context: Context): String =
        prefs(context).getString(KEY_LAST_URL, "") ?: ""

    fun setLastUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_LAST_URL, url).apply()
    }

    fun getOpenTabs(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_OPEN_TABS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    fun setOpenTabs(context: Context, urls: List<String>) {
        prefs(context).edit().putString(KEY_OPEN_TABS, json.encodeToString(urls)).apply()
    }

    fun isDesktopMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DESKTOP_MODE, false)

    fun setDesktopMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DESKTOP_MODE, enabled).apply()
    }

    fun isDrmL3EnforcerEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DRM_L3, true)

    fun setDrmL3EnforcerEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DRM_L3, enabled).apply()
    }

    fun getGlobalScalePercent(context: Context): Int =
        prefs(context).getInt(KEY_SCALE_PERCENT, 100).coerceIn(75, 160)

    fun setGlobalScalePercent(context: Context, percent: Int) {
        prefs(context).edit().putInt(KEY_SCALE_PERCENT, percent.coerceIn(75, 160)).apply()
    }

    fun getUserAgentProfile(context: Context): UserAgentProfile {
        val key = prefs(context).getString(KEY_UA_PROFILE, UserAgentProfile.ANDROID_CHROME.storageKey)
        return UserAgentProfile.entries.firstOrNull { it.storageKey == key }
            ?: UserAgentProfile.ANDROID_CHROME
    }

    fun setUserAgentProfile(context: Context, profile: UserAgentProfile) {
        prefs(context).edit().putString(KEY_UA_PROFILE, profile.storageKey).apply()
    }

    fun getCustomUserAgent(context: Context): String =
        prefs(context).getString(KEY_CUSTOM_UA, "") ?: ""

    fun setCustomUserAgent(context: Context, ua: String) {
        prefs(context).edit().putString(KEY_CUSTOM_UA, ua.trim()).apply()
    }

    fun getThemeMode(context: Context): AppThemeMode {
        val key = prefs(context).getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        return AppThemeMode.entries.firstOrNull { it.name == key } ?: AppThemeMode.DARK
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun isHostAllowedCleartext(context: Context, host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val set = prefs(context).getStringSet(KEY_ALLOWED_CLEARTEXT, emptySet()) ?: emptySet()
        return set.contains(host.lowercase())
    }

    fun addAllowedCleartextHost(context: Context, host: String) {
        val current = prefs(context).getStringSet(KEY_ALLOWED_CLEARTEXT, emptySet())?.toMutableSet()
            ?: mutableSetOf()
        current.add(host.lowercase())
        prefs(context).edit().putStringSet(KEY_ALLOWED_CLEARTEXT, current).apply()
    }

    fun clearAllowedCleartextHosts(context: Context) {
        prefs(context).edit().remove(KEY_ALLOWED_CLEARTEXT).apply()
    }
}
